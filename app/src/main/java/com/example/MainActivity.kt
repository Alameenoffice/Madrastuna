package com.example

import com.example.util.FirebaseAuthTokenHelper

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.*
import com.example.ui.components.AdminSubscriptionAndBroadcastBanner
import com.example.ui.components.DeveloperGovernanceRootOverlay
import com.example.ui.components.DeveloperTrialAndGraceBanner
import com.example.ui.components.Base64AvatarImage
import com.example.ui.components.DeveloperSystemBroadcastBanner
import com.example.ui.components.DigitalStudentIdDialog
import com.example.ui.components.formatCleanDate
import com.example.ui.components.toThreeDIllustrationType
import com.example.ui.components.GlobalImageLightboxDialog
import com.example.ui.components.ParentMultiChildSwitcherBar
import com.example.ui.components.ParentStudentCanteenWalletDialog
import com.example.ui.components.SmartCanteenPosAndWalletDialog
import com.example.ui.components.SoftWaveMeshBackground
import com.example.ui.components.ProgressiveInfiniteScrollFooter
import com.example.ui.components.SchoolHolidaysManagementModalDialog
import com.example.ui.components.StudentActivitiesLinearVector
import com.example.ui.components.ThreeDIllustrationBox
import com.example.ui.components.ThreeDIllustrationType
import com.example.ui.components.UrgentSchoolAlertModalDialog
import com.example.ui.components.VectorActionButton
import com.example.ui.screens.*
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldFoil
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmGoldLight
import com.example.util.DocumentAndIdExporter
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    @android.webkit.JavascriptInterface
    fun setAppIcon(aliasName: String) {
        com.example.util.AppIconSwitcherHelper.changeLauncherIcon(this, aliasName)
    }

    @android.webkit.JavascriptInterface
    fun changeLauncherIcon(themeKey: String) {
        com.example.util.AppIconSwitcherHelper.changeLauncherIcon(this, themeKey)
    }

    @android.webkit.JavascriptInterface
    fun isBiometricAvailable(): Boolean {
        return com.example.util.BiometricAuthHelper.isBiometricAvailable(this)
    }

    @android.webkit.JavascriptInterface
    fun authenticateBiometric() {
        runOnUiThread {
            com.example.util.BiometricAuthHelper.authenticateBiometric(
                context = this,
                title = com.example.util.BiometricAuthHelper.DEFAULT_PROMPT_TITLE,
                subtitle = com.example.util.BiometricAuthHelper.DEFAULT_PROMPT_SUBTITLE,
                onSuccess = {},
                onError = {}
            )
        }
    }

    private val notificationDeepLinkState = mutableStateOf<NotificationLaunchAction?>(null)

    private data class NotificationLaunchAction(
        val id: Long = System.nanoTime(),
        val targetSectionName: String = "",
        val liveRoomId: String = "",
        val liveSchoolId: String = "",
        val autoEnterLiveRoom: Boolean = false
    )

    private fun extractNotificationAction(intent: android.content.Intent?): NotificationLaunchAction? {
        if (intent == null) return null
        val uri = intent.data
        val isMadrasatiLiveUri = uri != null &&
            uri.scheme.equals("madrasati", ignoreCase = true) &&
            uri.host.equals("live", ignoreCase = true)
        val uriRoomId = if (isMadrasatiLiveUri) uri?.getQueryParameter("roomId").orEmpty().trim() else ""
        val uriSchoolId = if (isMadrasatiLiveUri) uri?.getQueryParameter("schoolId").orEmpty().trim() else ""

        val openBroadcast = intent.getBooleanExtra("open_live_broadcast", false) || isMadrasatiLiveUri
        val sectionName = intent.getStringExtra(com.example.util.SystemNotificationHelper.EXTRA_TARGET_SECTION).orEmpty()
        val roomId = intent.getStringExtra(com.example.util.SystemNotificationHelper.EXTRA_LIVE_ROOM_ID)
            .orEmpty().trim().ifBlank { uriRoomId }
        val schoolId = intent.getStringExtra(com.example.util.SystemNotificationHelper.EXTRA_LIVE_SCHOOL_ID)
            .orEmpty().trim().ifBlank { uriSchoolId }
        val autoEnter = intent.getBooleanExtra(com.example.util.SystemNotificationHelper.EXTRA_AUTO_ENTER_ROOM, false) ||
            isMadrasatiLiveUri

        if (!openBroadcast && sectionName.isBlank() && roomId.isBlank()) return null
        return NotificationLaunchAction(
            targetSectionName = sectionName.ifBlank {
                if (openBroadcast) AppSection.LIVE_AUDIO_BROADCAST.name else ""
            },
            liveRoomId = roomId,
            liveSchoolId = schoolId,
            autoEnterLiveRoom = autoEnter || openBroadcast
        )
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationAction(intent)?.let { action ->
            notificationDeepLinkState.value = action
        }
    }

    override fun onStop() {
        super.onStop()
        com.example.util.SmartDesktopStatusManager.applyPendingLauncherIcon(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseAuthTokenHelper.init(applicationContext)
        enableEdgeToEdge()
        com.example.util.SystemNotificationHelper.ensureChannelCreated(this)
        extractNotificationAction(intent)?.let { action ->
            notificationDeepLinkState.value = action
        }
        setContent {
            val schoolViewModel: SchoolViewModel = viewModel()
            val isDarkMode by schoolViewModel.isDarkMode.collectAsState()
            val currentUser by schoolViewModel.currentUser.collectAsState()
            val students by schoolViewModel.students.collectAsState()
            val selectedParentChildId by schoolViewModel.selectedParentChildId.collectAsState()
            val schoolConfig by schoolViewModel.schoolConfig.collectAsState()
            androidx.compose.runtime.LaunchedEffect(schoolConfig.schoolId) {
                val sid = schoolConfig.schoolId.trim()
                while (true) {
                    com.example.data.DeveloperPortalBridge.syncInBackground(sid)
                    kotlinx.coroutines.delay(8_000L)
                }
            }
            val liveDevGov by com.example.data.DeveloperPortalBridge.state.collectAsState()
            androidx.compose.runtime.LaunchedEffect(liveDevGov.lastSyncedAt) {
                if (liveDevGov.lastSyncedAt > 0L && liveDevGov.schoolId.isNotBlank()) {
                    schoolViewModel.applyDeveloperPortalConfigSync(
                        schoolId = liveDevGov.schoolId,
                        schoolName = liveDevGov.schoolName,
                        subscriptionExpiryDate = liveDevGov.subscriptionExpiryDate,
                        isActive = liveDevGov.isActive,
                        isSuspended = liveDevGov.isSuspended
                    )
                }
                if (liveDevGov.lastSyncedAt > 0L && liveDevGov.broadcastsSynced) { schoolViewModel.applyDeveloperPortalBroadcasts(liveDevGov.broadcasts) }
            }
            val pendingNotifAction by notificationDeepLinkState

            val isFeminineTheme: Boolean = remember(currentUser, students, selectedParentChildId, schoolConfig.schoolGenderType) {
                val user = currentUser
                if (user != null) {
                    val linkedStudent = when (user.role) {
                        UserRole.STUDENT -> students.firstOrNull {
                            it.id == user.linkedStudentId ||
                                it.studentUsername.equals(user.username, ignoreCase = true) ||
                                it.studentName.trim() == user.fullName.trim()
                        }
                        UserRole.PARENT -> {
                            val children = schoolViewModel.getChildrenForParent(user)
                            children.firstOrNull { it.id == selectedParentChildId } ?: children.firstOrNull()
                        }
                        else -> null
                    }
                    user.isFemale || (linkedStudent?.isFemale == true)
                } else {
                    schoolConfig.schoolGenderType.contains("بنات")
                }
            }

            MyApplicationTheme(
                darkTheme = isDarkMode,
                isFeminineTheme = false
            ) {
                com.example.util.SmartDesktopStatusEffect(viewModel = schoolViewModel)
                DeveloperGovernanceRootOverlay {
                    MadrasatiRootApp(
                    viewModel = schoolViewModel,
                    pendingExternalSectionName = pendingNotifAction?.targetSectionName.orEmpty(),
                    pendingExternalLiveRoomId = pendingNotifAction?.liveRoomId.orEmpty(),
                    pendingExternalLiveSchoolId = pendingNotifAction?.liveSchoolId.orEmpty(),
                    pendingExternalAutoEnterRoom = pendingNotifAction?.autoEnterLiveRoom == true,
                    pendingExternalActionToken = pendingNotifAction?.id ?: 0L,
                    onConsumeExternalAction = { notificationDeepLinkState.value = null }
                )
                }
            }
        
    
            }
        }
}

@Composable
fun MadrasatiRootApp(
    viewModel: SchoolViewModel,
    pendingExternalSectionName: String = "",
    pendingExternalLiveRoomId: String = "",
    pendingExternalLiveSchoolId: String = "",
    pendingExternalAutoEnterRoom: Boolean = false,
    pendingExternalActionToken: Long = 0L,
    onConsumeExternalAction: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val onboardingSeen by viewModel.onboardingSeen.collectAsState()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isDeveloperAuthenticated by viewModel.isDeveloperAuthenticated.collectAsState()
    val isSchoolSetupUnlocked by viewModel.isSchoolSetupUnlocked.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()
    val discoveredSchoolName by viewModel.discoveredSchoolName.collectAsState()
    val loginConnectingMessage by viewModel.loginConnectingMessage.collectAsState()
    val appUpdateConfig by viewModel.appUpdateConfig.collectAsState()
    val dismissedUpdateVersion by viewModel.dismissedUpdateVersion.collectAsState()
    val occasionThemeConfig by viewModel.occasionThemeConfig.collectAsState()
    val biometricCredentials by viewModel.biometricCredentials.collectAsState()
    val loginLockoutUntilMs by viewModel.loginLockoutUntilMs.collectAsState()
    val failedLoginAttemptsCount by viewModel.failedLoginAttemptsCount.collectAsState()
    val isSchoolGatePassed by viewModel.isSchoolGatePassed.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        com.example.util.SystemNotificationHelper.ensureChannelCreated(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Lightweight Real-Time Presence Lifecycle Observer + Background Alert Follow-Up Scheduler
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppStopped()
                    val session = com.example.util.BackgroundSessionStore.loadSession(context)
                    if (session.isLoggedIn && session.schoolId.isNotBlank()) {
                        com.example.util.BackgroundAlertMonitorScheduler.schedulePeriodicMonitoring(context)
                        com.example.util.BackgroundAlertMonitorScheduler.scheduleQuickFollowUp(context, delayMs = 75_000L)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(toastAlert?.id) {
        if (toastAlert != null) {
            delay(3600)
            viewModel.dismissToastAlert()
        }
    }

    LaunchedEffect(occasionThemeConfig.themeType, occasionThemeConfig.launcherAliasName) {
        com.example.util.AppIconSwitcherHelper.changeLauncherIcon(
            context,
            occasionThemeConfig.effectiveAliasName.ifBlank { occasionThemeConfig.themeType.name }
        )
    }

    val activeDiscoveredSchoolName = remember(
        discoveredSchoolName,
        schoolConfig.isSetupCompleted,
        schoolConfig.schoolId,
        schoolConfig.schoolName,
        biometricCredentials?.schoolName
    ) {
        val cleanCfgName = schoolConfig.schoolName.trim()
        val hasValidCfgName = cleanCfgName.isNotBlank() && cleanCfgName != "مدرستي الذكية" &&
            (schoolConfig.isSetupCompleted || schoolConfig.schoolId.isNotBlank())
        when {
            discoveredSchoolName?.trim()?.takeIf { it.isNotBlank() && it != "مدرستي الذكية" } != null -> discoveredSchoolName?.trim()
            hasValidCfgName -> cleanCfgName
            !biometricCredentials?.schoolName.isNullOrBlank() -> biometricCredentials?.schoolName?.trim()
            else -> null
        }
    }
    val activeSchoolLogoBase64 = remember(schoolConfig.isSetupCompleted, schoolConfig.schoolId, schoolConfig.logoBase64) {
        if (schoolConfig.isSetupCompleted && schoolConfig.schoolId.isNotBlank()) schoolConfig.logoBase64 else ""
    }

    var showSplashScreen by remember { mutableStateOf(true) }
    val showSmartWelcomeHubRoot by viewModel.showSmartWelcomeHub.collectAsState()
    val userUiPrefsRoot by viewModel.userInterfacePreferences.collectAsState()
    val platformPresenceRoot by viewModel.platformPresenceSummary.collectAsState()
    val rootStudents by viewModel.students.collectAsState()
    val rootAccounts by viewModel.accounts.collectAsState()
    val rootValidStudentIds = remember(rootStudents) {
        rootStudents.map { it.id.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val rootExcludedStaffIds = remember(rootAccounts) {
        rootAccounts
            .filter { it.role == UserRole.ADMIN || it.role == UserRole.TEACHER || it.isBusDriverAccount }
            .flatMap { listOf(it.id.trim(), it.username.trim()) }
            .filter { it.isNotEmpty() }
            .toSet()
    }
    val rootExcludedStaffNames = remember(rootAccounts) {
        rootAccounts
            .filter { it.role == UserRole.ADMIN || it.role == UserRole.TEACHER || it.isBusDriverAccount }
            .map { it.fullName.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }
    var showDriverReadingOasisOverlay by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !onboardingSeen -> {
                OnboardingScreen(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onFinishOnboarding = { viewModel.completeOnboarding() },
                    occasionThemeConfig = occasionThemeConfig,
                    discoveredSchoolName = activeDiscoveredSchoolName,
                    schoolLogoBase64 = activeSchoolLogoBase64
                )
            }
            isDeveloperAuthenticated -> {
                DeveloperControlPanelScreen(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() }
                )
            }
            isSchoolSetupUnlocked -> {
                SchoolSetupScreen(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onCancelSetup = { viewModel.cancelSchoolSetupAndReturn() },
                    onCompleteSetup = { schoolName, address, schoolType, logoBase64, adminFullName, adminUsername, adminPassword, schoolStage ->
                        viewModel.setupSchoolAndAdmin(
                            schoolName = schoolName,
                            address = address,
                            schoolType = schoolType,
                            logoBase64 = logoBase64,
                            adminFullName = adminFullName,
                            adminUsername = adminUsername,
                            adminPassword = adminPassword,
                            schoolStage = schoolStage
                        )
                    },
                    onCompleteSetupWithAffiliation = { schoolName, address, schoolType, logoBase64, adminFullName, adminUsername, adminPassword, schoolStage, ministryAffiliation, schoolGenderType ->
                        viewModel.setupSchoolAndAdmin(
                            schoolName = schoolName,
                            address = address,
                            schoolType = schoolType,
                            logoBase64 = logoBase64,
                            adminFullName = adminFullName,
                            adminUsername = adminUsername,
                            adminPassword = adminPassword,
                            schoolStage = schoolStage,
                            ministryAffiliation = ministryAffiliation,
                            schoolGenderType = schoolGenderType
                        )
                    }
                )
            }
            currentUser == null && !isSchoolGatePassed -> {
                SchoolActivationGateScreen(
                    schoolConfig = schoolConfig,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onActivateSchoolAsAdmin = { schoolCode: String, adminPass: String, onResult: (Boolean, String) -> Unit ->
                        viewModel.verifyAndActivateSchoolGateAsAdmin(schoolCode, adminPass, onResult)
                    },
                    onVerifyActivatedSchoolCode = { schoolCode: String, onResult: (Boolean, String) -> Unit ->
                        viewModel.verifyActivatedSchoolCodeForAccess(schoolCode, onResult)
                    }
                )
            }
            currentUser == null -> {
                UnifiedLoginScreen(
                    schoolConfig = schoolConfig,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onLoginAttempt = { u, p -> viewModel.login(u, p) },
                    onVerifyActivationCode = { code, callback ->
                        viewModel.verifyActivationCodeAndUnlockSetup(code, callback)
                    },
                    discoveredSchoolName = discoveredSchoolName,
                    loginConnectingMessage = loginConnectingMessage,
                    onUsernameChanged = { u -> viewModel.previewSchoolNameByUsername(u) },
                    occasionThemeConfig = occasionThemeConfig,
                    loginLockoutUntilMs = loginLockoutUntilMs,
                    failedLoginAttemptsCount = failedLoginAttemptsCount,
                    biometricCredentials = biometricCredentials,
                    onBiometricLogin = { viewModel.loginWithSavedBiometrics() },
                    onShowErrorToast = { errMsg -> viewModel.showToastAlert(errMsg, isSuccess = false) },
                    hasActiveTopToast = toastAlert != null,
                    onSwitchSchoolCodeGate = { viewModel.returnToSchoolSecurityGate() }
                )
            }
            currentUser?.isBusDriverAccount == true -> {
                val activeDriver = currentUser!!
                when {
                    showDriverReadingOasisOverlay -> {
                        BackHandler { showDriverReadingOasisOverlay = false }
                        com.example.reading.ReadingOasisScreen(
                            schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
                            studentId = activeDriver.id.ifBlank { "driver_user" },
                            studentName = activeDriver.fullName.ifBlank { "بطل القراءة" },
                            studentGrade = "",
                            isStudentParticipant = false,
                            validStudentIds = rootValidStudentIds,
                            excludedStaffIds = rootExcludedStaffIds,
                            excludedStaffNames = rootExcludedStaffNames,
                            onClose = { showDriverReadingOasisOverlay = false }
                        )
                    }
                    showSmartWelcomeHubRoot -> {
                        BackHandler { viewModel.dismissSmartWelcomeHubToClassic() }
                        SmartWelcomeHubScreen(
                            currentUser = activeDriver,
                            schoolName = schoolConfig.schoolName,
                            presenceSummary = platformPresenceRoot,
                            canManageCanteen = false,
                            isStudentSubscribedToTransport = false,
                            isSmartHubPinned = userUiPrefsRoot.isSmartHubDefault,
                            onOpenReadingOasis = { showDriverReadingOasisOverlay = true },
                            onNavigateSection = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onOpenSmartAdvisor = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onOpenManagementCenter = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onOpenLivePresence = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onOpenCanteenPos = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onOpenStudentWallet = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onOpenNotifications = { viewModel.dismissSmartWelcomeHubToClassic() },
                            onTogglePinAsDefault = { enabled -> viewModel.setSmartWelcomeHubAsDefaultHome(enabled) },
                            onGoToClassicHome = { viewModel.dismissSmartWelcomeHubToClassic() }
                        )
                    }
                    else -> {
                        com.example.ui.screens.DriverExclusiveScannerScreen(viewModel = viewModel)
                    }
                }
            }
            currentUser?.isDedicatedCanteenAccount == true -> {
                com.example.ui.screens.DedicatedCanteenStaffPortalScreen(viewModel = viewModel)
            }
            else -> {
                AuthenticatedMainPlatform(
                    viewModel = viewModel,
                    pendingExternalSectionName = pendingExternalSectionName,
                    pendingExternalLiveRoomId = pendingExternalLiveRoomId,
                    pendingExternalLiveSchoolId = pendingExternalLiveSchoolId,
                    pendingExternalAutoEnterRoom = pendingExternalAutoEnterRoom,
                    pendingExternalActionToken = pendingExternalActionToken,
                    onConsumeExternalAction = onConsumeExternalAction
                )
            }
        }

        // Choreographed Multi-Element Vector Splash Screen on Launch
        AnimatedVisibility(
            visible = showSplashScreen,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(420)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(9999f)
        ) {
            com.example.ui.components.ChoreographedSplashScreen(
                discoveredSchoolName = activeDiscoveredSchoolName,
                schoolLogoBase64 = activeSchoolLogoBase64,
                isDarkMode = isDarkMode,
                onSplashFinished = { showSplashScreen = false }
            )
        }

        // Global Smooth Interactive Image Lightbox Dialog
        GlobalImageLightboxDialog()

        // Global Remote App Update Notification Modal / Banner (Managed by System Developer)
        val shouldShowUpdateModal = appUpdateConfig.isUpdateActive &&
            appUpdateConfig.apkDownloadUrl.isNotBlank() &&
            !isDeveloperAuthenticated &&
            (appUpdateConfig.isForceUpdate || dismissedUpdateVersion != appUpdateConfig.latestVersionName)

        if (shouldShowUpdateModal) {
            AlertDialog(
                onDismissRequest = {
                    if (!appUpdateConfig.isForceUpdate) {
                        viewModel.dismissAppUpdateBannerLocally()
                    }
                },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = DeepEmerald,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = "تحديث جديد متوفر للمنصة (${appUpdateConfig.latestVersionName})",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = appUpdateConfig.releaseNotes.ifBlank {
                                "يتوفر إصدار محدث من منصة مدرستي الذكية يتضمن مزايا وتحسينات جديدة."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (appUpdateConfig.isForceUpdate) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DangerRed.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "هذا التحديث إلزامي لضمان عمل كافة الخدمات السحابية بسلاسة.",
                                    modifier = Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DangerRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(appUpdateConfig.apkDownloadUrl)
                                )
                                context.startActivity(intent)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = Color(0xFFA7F3D0))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تحديث الآن", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    if (!appUpdateConfig.isForceUpdate) {
                        TextButton(onClick = { viewModel.dismissAppUpdateBannerLocally() }) {
                            Text("لاحقاً")
                        }
                    }
                }
            )
        }

        // Global 3D Glassmorphic Toast / Action Banner with Pulsing Icon & Haptic Feedback
        val hapticFeedback = LocalHapticFeedback.current
        LaunchedEffect(toastAlert?.timestamp) {
            if (toastAlert != null) {
                runCatching { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress) }
            }
        }
        val toastPulseTransition = rememberInfiniteTransition(label = "global_toast_pulse")
        val toastIconScale by toastPulseTransition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "toast_icon_scale"
        )

        // Gentle Non-Blocking Background Sync Wave Indicator for First-Time Fast Login
        val isBackgroundSyncing by viewModel.isBackgroundSyncing.collectAsState()
        AnimatedVisibility(
            visible = isBackgroundSyncing && toastAlert == null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp)
                .zIndex(9998f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF065F46).copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA7F3D0).copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFFA7F3D0)
                    )
                    Text(
                        text = "جاري استكمال مزامنة السجلات السحابية بالخلفية...",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toastAlert != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .zIndex(Float.MAX_VALUE)
        ) {
            val alert = toastAlert
            if (alert != null) {
                var dragOffsetX by remember(alert.id) { mutableFloatStateOf(0f) }
                var dragOffsetY by remember(alert.id) { mutableFloatStateOf(0f) }
                val animatedOffsetX by animateFloatAsState(
                    targetValue = dragOffsetX,
                    animationSpec = tween(durationMillis = 120),
                    label = "toast_drag_x"
                )
                val animatedOffsetY by animateFloatAsState(
                    targetValue = dragOffsetY,
                    animationSpec = tween(durationMillis = 120),
                    label = "toast_drag_y"
                )
                val dragAlpha = (1f - ( kotlin.math.abs(animatedOffsetX) / 320f ) - ( kotlin.math.abs(animatedOffsetY.coerceAtMost(0f)) / 140f ))
                    .coerceIn(0.2f, 1f)

                val toastBgColor = if (alert.isSuccess) {
                    Color(0xFFECFDF5)
                } else {
                    Color(0xFFFDE8E8)
                }
                val toastBorderColor = if (alert.isSuccess) {
                    Color(0xFFA7F3D0)
                } else {
                    Color(0xFFF8B4B4)
                }
                val toastContentColor = if (alert.isSuccess) {
                    Color(0xFF065F46)
                } else {
                    Color(0xFF9B1C1C)
                }

                Surface(
                    color = toastBgColor,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, toastBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = animatedOffsetX
                            translationY = animatedOffsetY
                            alpha = dragAlpha
                        }
                        .pointerInput(alert.id) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (dragOffsetY < -36f || kotlin.math.abs(dragOffsetX) > 80f) {
                                        viewModel.dismissToastAlert()
                                    } else {
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    }
                                },
                                onDragCancel = {
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount.x
                                    dragOffsetY = (dragOffsetY + dragAmount.y).coerceAtMost(20f)
                                }
                            )
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("global_toast_alert_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (alert.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = toastContentColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = toastIconScale
                                        scaleY = toastIconScale
                                    }
                            )
                            Text(
                                text = alert.message,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = toastContentColor
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissToastAlert() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق التنبيه",
                                tint = toastContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Executive Technical Offline Screen + Direct Offline Reading Oasis Access
        val isNetworkOnline by viewModel.isNetworkOnline.collectAsState()
        val isCheckingNetworkNow by viewModel.isCheckingNetworkNow.collectAsState()
        val offlineSchoolCfg by viewModel.schoolConfig.collectAsState()
        val canUseOfflineOasis = offlineSchoolCfg.schoolStage == com.example.model.SchoolStage.PRIMARY && offlineSchoolCfg.oasesConfig.readingOasisEnabled
        val rootSelectedChildId by viewModel.selectedParentChildId.collectAsState()
        var showOfflineReadingOasis by remember { mutableStateOf(false) }

        LaunchedEffect(currentUser?.id) {
            if (currentUser == null) {
                showOfflineReadingOasis = false
            }
        }

        AnimatedVisibility(
            visible = !isNetworkOnline && !showOfflineReadingOasis,
            enter = fadeIn(animationSpec = tween(260)),
            exit = fadeOut(animationSpec = tween(220)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(99999f)
        ) {
            com.example.ui.components.ExecutiveOfflineScreen(
                isCheckingNow = isCheckingNetworkNow,
                isUserLoggedIn = currentUser != null,
                showReadingOasisOption = canUseOfflineOasis,
                onRetryConnection = { viewModel.triggerImmediateCloudResync() },
                onOpenOfflineReadingOasis = {
                    if (currentUser != null && canUseOfflineOasis) {
                        showOfflineReadingOasis = true
                    }
                }
            )
        }

        if (showOfflineReadingOasis && currentUser != null) {
            val user = currentUser!!
            val offlineStudent = remember(rootStudents, user, rootSelectedChildId) {
                when (user.role) {
                    UserRole.PARENT -> {
                        val children = viewModel.getChildrenForParent(user)
                        children.firstOrNull { it.id == rootSelectedChildId }
                            ?: children.firstOrNull { it.id == user.linkedStudentId }
                            ?: children.firstOrNull()
                    }
                    UserRole.STUDENT -> {
                        rootStudents.firstOrNull {
                            it.id == user.linkedStudentId ||
                                it.studentUsername.equals(user.username, ignoreCase = true)
                        }
                    }
                    else -> null
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100000f)
            ) {
                BackHandler { showOfflineReadingOasis = false }
                val isOfflineStudentParticipant = !user.isBusDriverAccount &&
                    (user.role == UserRole.STUDENT || (user.role == UserRole.PARENT && offlineStudent != null))
                com.example.reading.ReadingOasisScreen(
                    schoolCode = schoolConfig.schoolId.ifBlank { "default_school" },
                    studentId = offlineStudent?.id?.ifBlank { user.id } ?: user.id,
                    studentName = offlineStudent?.studentName?.ifBlank { user.fullName } ?: user.fullName.ifBlank { "بطل القراءة" },
                    studentGrade = offlineStudent?.gradeClass.orEmpty(),
                    isStudentParticipant = isOfflineStudentParticipant,
                    validStudentIds = rootValidStudentIds,
                    excludedStaffIds = rootExcludedStaffIds,
                    excludedStaffNames = rootExcludedStaffNames,
                    onClose = { showOfflineReadingOasis = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedMainPlatform(
    viewModel: SchoolViewModel,
    pendingExternalSectionName: String = "",
    pendingExternalLiveRoomId: String = "",
    pendingExternalLiveSchoolId: String = "",
    pendingExternalAutoEnterRoom: Boolean = false,
    pendingExternalActionToken: Long = 0L,
    onConsumeExternalAction: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isSideDrawerEnabled by viewModel.isSideDrawerEnabled.collectAsState()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val activeSection by viewModel.activeSection.collectAsState()
    val allNotifications by viewModel.notifications.collectAsState()
    val latestBannerAlert by viewModel.latestBannerAlert.collectAsState()
    val allStudents by viewModel.students.collectAsState()
    val allAccounts by viewModel.accounts.collectAsState()
    val selectedParentChildId by viewModel.selectedParentChildId.collectAsState()
    val developerBroadcasts by viewModel.developerBroadcasts.collectAsState()
    val dismissedBroadcastIds by viewModel.dismissedBroadcastIds.collectAsState()
    val occasionThemeConfig by viewModel.occasionThemeConfig.collectAsState()

    val featureSettings by viewModel.featureSettings.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val userNotificationReadState by viewModel.userNotificationReadState.collectAsState()
    val notifications = remember(allNotifications, currentUser, allStudents, userNotificationReadState) {
        viewModel.getScopedNotificationsForUser(currentUser)
    }

    val parentChildren = remember(allStudents, currentUser) {
        viewModel.getChildrenForParent(currentUser)
    }
    val selectedParentChild = remember(parentChildren, selectedParentChildId, currentUser) {
        parentChildren.firstOrNull { it.id == selectedParentChildId }
            ?: parentChildren.firstOrNull { it.id == currentUser?.linkedStudentId }
            ?: parentChildren.firstOrNull()
    }

    val loggedInStudentRecord = remember(allStudents, currentUser) {
        if (currentUser?.role == UserRole.STUDENT) {
            allStudents.firstOrNull {
                it.id == currentUser?.linkedStudentId ||
                    it.studentUsername.equals(currentUser?.username ?: "", ignoreCase = true)
            }
        } else null
    }

    val showUrgentAlertModal by viewModel.showUrgentAlertModal.collectAsState()
    val showHolidaysModal by viewModel.showHolidaysModal.collectAsState()
    val holidaysConfig by viewModel.holidaysConfig.collectAsState()
    val showIndexedLeaveRequestsModal by viewModel.showIndexedLeaveRequestsModal.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()
    val toastAlert by viewModel.toastAlert.collectAsState()

    val pendingLeaveRequestsCount = remember(leaveRequests, schoolConfig.schoolId) {
        leaveRequests.count {
            (it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId) &&
                it.status == LeaveRequestStatus.PENDING
        }
    }

    var idCardDialogStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showCanteenPosDialogFromDrawer by remember { mutableStateOf(false) }
    var showStudentWalletDialogFromDrawer by remember { mutableStateOf(false) }
    var showReadingOasisOverlay by remember { mutableStateOf(false) }
    var readingOasisStartInLeaderboard by remember { mutableStateOf(false) }
    var showMathOasisOverlay by remember { mutableStateOf(false) }
    var showQuranOasisOverlay by remember { mutableStateOf(false) }
    var showEnglishOasisOverlay by remember { mutableStateOf(false) }
    var activeLiveAudioRoom by remember { mutableStateOf<com.example.livebroadcast.LiveAudioRoom?>(null) }
    var showPresenceSheetFromWelcomeHub by remember { mutableStateOf(false) }

    val activeLiveSchoolCode = schoolConfig.schoolId.ifBlank { "default_school" }
    LaunchedEffect(activeLiveSchoolCode) {
        com.example.livebroadcast.LiveAudioBroadcastCloudStore.startObservingSchool(context, activeLiveSchoolCode)
        com.example.livebroadcast.LiveAudioBroadcastCloudStore.fetchZegoConfig(context)
    }

    val allLiveBroadcastRooms by com.example.livebroadcast.LiveAudioBroadcastCloudStore.rooms.collectAsState()
    val dismissedUrgentInviteIds = remember { mutableStateListOf<String>() }
    val chimedUrgentInviteIds = remember { mutableStateListOf<String>() }
    var pendingUrgentInvite by remember {
        mutableStateOf<Pair<com.example.livebroadcast.LiveRoomUrgentInvite, com.example.livebroadcast.LiveAudioRoom>?>(null)
    }
    var showLiveNotifPermissionRationale by remember { mutableStateOf(false) }
    var showBatteryOptGuidanceDialog by remember { mutableStateOf(false) }
    val liveNotifPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.showToastAlert("تم تفعيل إشعارات البث الصوتي المباشر بنجاح", isSuccess = true)
            if (com.example.util.SystemNotificationHelper.shouldShowBatteryOptimizationPrompt(context)) {
                com.example.util.SystemNotificationHelper.markBatteryOptimizationPromptShown(context)
                showBatteryOptGuidanceDialog = true
            }
        }
    }

    // Keep closed-app Background Alert Monitor synced with current logged-in session
    LaunchedEffect(
        currentUser?.id,
        currentUser?.role,
        schoolConfig.schoolId,
        schoolConfig.schoolName,
        schoolConfig.logoBase64,
        loggedInStudentRecord?.gradeClass,
        parentChildren
    ) {
        val user = currentUser
        val sid = schoolConfig.schoolId.ifBlank { "default_school" }
        if (user != null && sid.isNotBlank()) {
            val gradesSet = buildSet {
                loggedInStudentRecord?.gradeClass?.takeIf { it.isNotBlank() }?.let { add(it) }
                parentChildren.forEach { child ->
                    if (child.gradeClass.isNotBlank()) add(child.gradeClass)
                }
            }
            com.example.util.NotificationVisualRenderer.cacheSchoolLogoBase64(context, sid, schoolConfig.logoBase64)
            com.example.util.BackgroundSessionStore.saveActiveSession(
                context = context,
                schoolId = sid,
                schoolName = schoolConfig.schoolName,
                userId = user.id,
                userRole = user.role,
                studentGrades = gradesSet
            )
            com.example.util.BackgroundAlertMonitorScheduler.scheduleAll(context)
            // One-time smart battery optimization exemption guide for reliable background notifications
            if (com.example.util.SystemNotificationHelper.hasNotificationPermission(context) &&
                com.example.util.SystemNotificationHelper.shouldShowBatteryOptimizationPrompt(context)
            ) {
                delay(2200L)
                com.example.util.SystemNotificationHelper.markBatteryOptimizationPromptShown(context)
                showBatteryOptGuidanceDialog = true
            }
        } else {
            com.example.util.BackgroundSessionStore.clearSession(context)
            com.example.util.BackgroundAlertMonitorScheduler.cancelAll(context)
        }
    }

    // Deduplicated external notification whenever a new or updated Developer / Platform Announcement arrives
    LaunchedEffect(developerBroadcasts, currentUser?.id, currentUser?.role, schoolConfig.schoolId) {
        val user = currentUser ?: return@LaunchedEffect
        val latest = developerBroadcasts.firstOrNull {
            it.matchesAudience(schoolConfig.schoolId, user.role)
        } ?: return@LaunchedEffect
        com.example.util.SystemNotificationHelper.showAnnouncementNotificationOnce(
            context = context,
            dedupKey = "bg_dev_broadcast_${latest.dismissalFingerprint}",
            title = latest.title.ifBlank { "تعميم إدارة المنصة" },
            body = latest.message.ifBlank { latest.title },
            isUrgentAdmin = false,
            schoolId = schoolConfig.schoolId,
            logoBase64 = schoolConfig.logoBase64
        )
    }

    fun requestLiveNotificationPermissionGentlyIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            !com.example.util.SystemNotificationHelper.hasNotificationPermission(context) &&
            !com.example.util.SystemNotificationHelper.hasAskedNotificationPermission(context)
        ) {
            com.example.util.SystemNotificationHelper.markAskedNotificationPermission(context)
            showLiveNotifPermissionRationale = true
        }
    }

    fun enterLiveAudioRoomGuarded(room: com.example.livebroadcast.LiveAudioRoom) {
        val user = currentUser
        if (user != null && user.role != UserRole.ADMIN && room.isUserBanned(user.id)) {
            viewModel.showToastAlert(
                "تم حظرك من الدخول لهذا البث الصوتي من قِبل إدارة المدرسة",
                isSuccess = false
            )
            return
        }
        activeLiveAudioRoom = room
    }

    // Handle deep-link & notification taps (madrasati://live & "انضمام للبث الآن") with IO refresh & school validation
    LaunchedEffect(
        pendingExternalActionToken,
        currentUser?.id,
        activeLiveSchoolCode
    ) {
        if (pendingExternalActionToken == 0L || currentUser == null) return@LaunchedEffect
        val user = currentUser ?: return@LaunchedEffect
        val targetSection = AppSection.entries.firstOrNull {
            it.name.equals(pendingExternalSectionName, ignoreCase = true)
        }
        if (targetSection != null) {
            viewModel.dismissSmartWelcomeHubToClassic()
            viewModel.navigateToSection(targetSection)
        }
        if (pendingExternalAutoEnterRoom || pendingExternalLiveRoomId.isNotBlank()) {
            viewModel.dismissSmartWelcomeHubToClassic()
            viewModel.navigateToSection(AppSection.LIVE_AUDIO_BROADCAST)

            val expectedSchool = com.example.util.InputSanitizer.sanitizeSchoolId(pendingExternalLiveSchoolId)
            val currentSchool = com.example.util.InputSanitizer.sanitizeSchoolId(activeLiveSchoolCode)
            if (expectedSchool.isNotBlank() && currentSchool.isNotBlank() &&
                !expectedSchool.equals(currentSchool, ignoreCase = true)
            ) {
                viewModel.showToastAlert("هذا البث الصوتي تابع لمدرسة أخرى", isSuccess = false)
                onConsumeExternalAction()
                return@LaunchedEffect
            }

            // Fetch freshest rooms cleanly on Dispatchers.IO inside LiveAudioBroadcastCloudStore
            val fetchedRooms = runCatching {
                com.example.livebroadcast.LiveAudioBroadcastCloudStore.refreshRoomsFromCloud(
                    context = context,
                    rawSchoolId = activeLiveSchoolCode
                )
            }.getOrDefault(emptyList())
            val candidateRooms = if (fetchedRooms.isNotEmpty()) fetchedRooms else allLiveBroadcastRooms

            val exactRoom = if (pendingExternalLiveRoomId.isNotBlank()) {
                candidateRooms.firstOrNull { it.id == pendingExternalLiveRoomId }
            } else {
                null
            }

            val matchedLiveRoom = when {
                exactRoom != null && exactRoom.isLive -> exactRoom
                pendingExternalLiveRoomId.isBlank() -> candidateRooms.firstOrNull { r ->
                    r.isLive &&
                        (user.role == UserRole.ADMIN || !r.isUserBanned(user.id)) &&
                        com.example.livebroadcast.isUserIncludedInRoom(
                            room = r,
                            user = user,
                            linkedStudent = loggedInStudentRecord,
                            parentChildren = parentChildren
                        )
                }
                else -> null
            }

            if (matchedLiveRoom != null) {
                val isEligible = user.role == UserRole.ADMIN ||
                    com.example.livebroadcast.isUserIncludedInRoom(
                        room = matchedLiveRoom,
                        user = user,
                        linkedStudent = loggedInStudentRecord,
                        parentChildren = parentChildren
                    )
                if (!isEligible) {
                    viewModel.showToastAlert("هذا البث الصوتي مخصص لفئة أخرى من المدرسة", isSuccess = false)
                } else {
                    enterLiveAudioRoomGuarded(matchedLiveRoom)
                }
            } else {
                viewModel.showToastAlert("انتهى هذا البث الصوتي", isSuccess = false)
            }
            onConsumeExternalAction()
        } else {
            onConsumeExternalAction()
        }
    }

    LaunchedEffect(activeSection) {
        if (activeSection == AppSection.LIVE_AUDIO_BROADCAST) {
            requestLiveNotificationPermissionGentlyIfNeeded()
        }
    }

    // Global Real-Time Observer for New Live Broadcasts & Urgent Member Invites
    LaunchedEffect(
        allLiveBroadcastRooms,
        currentUser?.id,
        loggedInStudentRecord?.id,
        parentChildren,
        activeLiveAudioRoom?.id
    ) {
        val user = currentUser ?: return@LaunchedEffect
        val nowMs = System.currentTimeMillis()
        val eligibleLiveRooms = allLiveBroadcastRooms.filter { room ->
            room.isLive &&
                (user.role == UserRole.ADMIN || !room.isUserBanned(user.id)) &&
                com.example.livebroadcast.isUserIncludedInRoom(
                    room = room,
                    user = user,
                    linkedStudent = loggedInStudentRecord,
                    parentChildren = parentChildren
                )
        }

        if (eligibleLiveRooms.isNotEmpty()) {
            requestLiveNotificationPermissionGentlyIfNeeded()
        }

        // 1) Deduplicated external system notification whenever a new live broadcast starts
        eligibleLiveRooms.forEach { room ->
            val isFreshRoom = (nowMs - room.effectiveStartedAt) < 6L * 60L * 60L * 1000L
            if (room.hostId != user.id && isFreshRoom) {
                com.example.util.SystemNotificationHelper.showLiveBroadcastNotificationOnce(
                    context = context,
                    dedupKey = "live_room_${room.id}_${user.id}",
                    title = "بث صوتي مباشر الآن",
                    body = "${room.title} • بإشراف ${room.hostName}",
                    isUrgentInvite = false,
                    roomId = room.id,
                    roomTitle = room.title,
                    hostName = room.hostName,
                    schoolId = activeLiveSchoolCode,
                    schoolName = schoolConfig.schoolName
                )
            }
        }

        // 2) Urgent Member Invite ("تنبيه عضو للدخول"): chime + external notification + prominent in-app overlay
        val latestMatchingInvite: Pair<com.example.livebroadcast.LiveRoomUrgentInvite, com.example.livebroadcast.LiveAudioRoom>? =
            allLiveBroadcastRooms
                .filter { it.isLive && (user.role == UserRole.ADMIN || !it.isUserBanned(user.id)) }
                .flatMap { room ->
                    room.urgentInvites
                        .filter { inv ->
                            inv.targetUserId == user.id &&
                                inv.id !in dismissedUrgentInviteIds &&
                                (nowMs - inv.createdAt) < 15L * 60L * 1000L
                        }
                        .map { inv -> inv to room }
                }
                .maxByOrNull { it.first.createdAt }

        if (latestMatchingInvite != null) {
            val (invite, targetRoom) = latestMatchingInvite
            com.example.util.SystemNotificationHelper.showLiveBroadcastNotificationOnce(
                context = context,
                dedupKey = "urgent_invite_${invite.id}",
                title = "تنبيه عاجل للدخول للبث المباشر",
                body = "تدعوك ${invite.senderName} للانضمام فوراً إلى «${invite.roomTitle.ifBlank { targetRoom.title }}»",
                isUrgentInvite = true,
                roomId = targetRoom.id,
                roomTitle = invite.roomTitle.ifBlank { targetRoom.title },
                hostName = invite.senderName.ifBlank { targetRoom.hostName },
                schoolId = activeLiveSchoolCode,
                schoolName = schoolConfig.schoolName
            )
            if (activeLiveAudioRoom?.id != targetRoom.id) {
                if (invite.id !in chimedUrgentInviteIds) {
                    chimedUrgentInviteIds.add(invite.id)
                    com.example.util.SystemNotificationHelper.playGentleInviteChime(context)
                }
                pendingUrgentInvite = invite to targetRoom
            }
        } else {
            val currentShown = pendingUrgentInvite
            if (currentShown != null && allLiveBroadcastRooms.none { it.id == currentShown.second.id && it.isLive }) {
                pendingUrgentInvite = null
            }
        }
    }
    val showSmartWelcomeHub by viewModel.showSmartWelcomeHub.collectAsState()
    val userInterfacePreferences by viewModel.userInterfacePreferences.collectAsState()
    val platformPresenceSummary by viewModel.platformPresenceSummary.collectAsState()
    val canManageCanteen = remember(currentUser) {
        viewModel.canUserManageCanteen(currentUser)
    }
    val canManageTransport = remember(currentUser, schoolConfig) {
        viewModel.canUserManageTransport(currentUser)
    }
    val isStudentSubscribedToTransport = remember(currentUser, parentChildren, loggedInStudentRecord) {
        when (currentUser?.role) {
            UserRole.STUDENT -> loggedInStudentRecord?.isBusSubscribed == true
            UserRole.PARENT -> parentChildren.any { it.isBusSubscribed }
            else -> false
        }
    }

    LaunchedEffect(featureSettings, activeSection, schoolConfig.schoolType) {
        if (!featureSettings.qrAttendanceEnabled && idCardDialogStudent != null) {
            idCardDialogStudent = null
        }
        if (activeSection == AppSection.HONOR_ROLL && !featureSettings.honorRollEnabled) {
            viewModel.navigateToSection(AppSection.DASHBOARD)
        } else if (activeSection == AppSection.TUITION_FEES &&
            (schoolConfig.schoolType == SchoolType.PUBLIC || !featureSettings.tuitionEnabled)
        ) {
            viewModel.navigateToSection(AppSection.DASHBOARD)
        } else if (activeSection == AppSection.STUDENT_ACTIVITIES && !featureSettings.studentActivitiesEnabled) {
            viewModel.navigateToSection(AppSection.DASHBOARD)
        } else if (activeSection == AppSection.EVENTS_NEWS && !featureSettings.eventsGalleryEnabled) {
            viewModel.navigateToSection(AppSection.DASHBOARD)
        }
    }

    // إغلاق تلقائي لأي واحة يتم إيقافها لحظياً من لوحة مدير المدرسة دون حذف تقدّم الطالب
    LaunchedEffect(schoolConfig.schoolStage, schoolConfig.oasesConfig) {
        val oases = if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY) {
            schoolConfig.oasesConfig
        } else {
            com.example.model.SchoolOasesConfig(false, false, false, false)
        }
        if (showReadingOasisOverlay) {
            if (readingOasisStartInLeaderboard && !oases.anyEnabled) {
                showReadingOasisOverlay = false
                readingOasisStartInLeaderboard = false
            } else if (!readingOasisStartInLeaderboard && !oases.readingOasisEnabled) {
                showReadingOasisOverlay = false
            }
        }
        if (showMathOasisOverlay && !oases.mathOasisEnabled) {
            showMathOasisOverlay = false
        }
        if (showQuranOasisOverlay && !oases.quranOasisEnabled) {
            showQuranOasisOverlay = false
        }
        if (showEnglishOasisOverlay && !oases.englishOasisEnabled) {
            showEnglishOasisOverlay = false
        }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    // BackHandler to return to Dashboard from any secondary section
    BackHandler(enabled = activeSection != AppSection.DASHBOARD) {
        viewModel.navigateToSection(AppSection.DASHBOARD)
    }

    var showMadrasatiExitSheet by remember { mutableStateOf(false) }
    BackHandler(enabled = activeSection == AppSection.DASHBOARD) {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else {
            showMadrasatiExitSheet = true
        }
    }
    if (showMadrasatiExitSheet) {
        com.example.ui.components.MadrasatiExitConfirmSheet(
            onConfirmExit = {
                showMadrasatiExitSheet = false
                com.example.ui.components.exitMadrasatiHostActivity(context)
            },
            onDismiss = { showMadrasatiExitSheet = false }
        )
    }

    val allSections = remember(schoolConfig.schoolType, featureSettings, currentUser, canManageTransport) {
        buildList {
            add(AppSection.DASHBOARD to Icons.Filled.Dashboard)
            if (currentUser?.role == UserRole.STUDENT || currentUser?.role == UserRole.PARENT) {
                add(AppSection.STUDENT_PERSONAL_PROFILE to Icons.Filled.AccountBox)
            }
            if (currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.TEACHER) {
                add(AppSection.LIVE_OPERATIONS_RADAR to Icons.Filled.FactCheck)
            }
            if (currentUser?.role == UserRole.TEACHER) {
                add(AppSection.STAFF_SELF_ATTENDANCE to Icons.Filled.Fingerprint)
            }
            if (currentUser?.role == UserRole.ADMIN) {
                add(AppSection.GATE_LIVE_MONITOR to Icons.Filled.Visibility)
                add(AppSection.STAFF_ATTENDANCE_ADMIN to Icons.Filled.Fingerprint)
            }
            add(AppSection.ATTENDANCE to Icons.Filled.HowToReg)
            val canSeeTransportNav = when (currentUser?.role) {
                UserRole.ADMIN -> true
                UserRole.TEACHER -> canManageTransport
                UserRole.STUDENT, UserRole.PARENT -> featureSettings.busTrackingEnabled || schoolConfig.schoolType == SchoolType.PRIVATE
                else -> false
            }
            if (canSeeTransportNav) {
                add(AppSection.SCHOOL_TRANSPORT to Icons.Filled.DirectionsBus)
            }
            add(AppSection.STUDENT_COMPREHENSIVE_ARCHIVE to Icons.Filled.FolderShared)
            add(AppSection.SCHEDULE_HOMEWORK to Icons.Filled.CalendarMonth)
            add(AppSection.CURRICULUM_BOOKS to Icons.Filled.AutoStories)
            add(AppSection.SMART_CURRICULUM_PLAN to Icons.Filled.Timeline)
            add(AppSection.EXAMS_GRADES to Icons.Filled.Assessment)
            if (currentUser?.role == UserRole.TEACHER || currentUser?.role == UserRole.ADMIN) {
                add(AppSection.EXAM_QUESTIONS_GENERATOR to Icons.Filled.Description)
            }
            if (currentUser?.role != UserRole.STUDENT && currentUser?.role != UserRole.PARENT) {
                add(AppSection.RESULTS_ISSUANCE to Icons.Filled.WorkspacePremium)
            }
            if (featureSettings.studentActivitiesEnabled) {
                add(AppSection.STUDENT_ACTIVITIES to StudentActivitiesLinearVector)
            }
            if (featureSettings.honorRollEnabled) {
                add(AppSection.HONOR_ROLL to Icons.Filled.EmojiEvents)
            }
            add(AppSection.TEACHER_EVALUATION to Icons.Filled.Star)
            if (schoolConfig.schoolType == SchoolType.PRIVATE &&
                featureSettings.tuitionEnabled &&
                currentUser?.role != UserRole.TEACHER
            ) {
                add(AppSection.TUITION_FEES to Icons.Filled.AccountBalanceWallet)
            }
            add(AppSection.REPORTS_CHAT to Icons.Filled.Forum)
            add(AppSection.LIVE_AUDIO_BROADCAST to Icons.Filled.Podcasts)
            if (currentUser?.role != UserRole.STUDENT) {
                add(AppSection.CLASSROOM_LIVE_VIDEO to Icons.Filled.Videocam)
            }
            if (featureSettings.eventsGalleryEnabled) {
                add(AppSection.EVENTS_NEWS to Icons.Filled.PhotoLibrary)
            }
            if (currentUser?.role == UserRole.ADMIN) {
                add(AppSection.ADMIN_ACCOUNTS to Icons.Filled.ManageAccounts)
            }
            add(AppSection.SETTINGS to Icons.Filled.Settings)
        }
    }

    val bottomNavItems = remember(schoolConfig.schoolType, featureSettings) {
        buildList {
            add(AppSection.DASHBOARD to Icons.Filled.Dashboard)
            add(AppSection.ATTENDANCE to Icons.Filled.HowToReg)
            add(AppSection.SCHEDULE_HOMEWORK to Icons.Filled.MenuBook)
            add(AppSection.EXAMS_GRADES to Icons.Filled.Assessment)
            if (featureSettings.studentActivitiesEnabled) {
                add(AppSection.STUDENT_ACTIVITIES to StudentActivitiesLinearVector)
            } else if (featureSettings.honorRollEnabled) {
                add(AppSection.HONOR_ROLL to Icons.Filled.EmojiEvents)
            } else {
                add(AppSection.REPORTS_CHAT to Icons.Filled.Forum)
            }
        }
    }

    if (showReadingOasisOverlay) {
        val activeReadingStudent = if (currentUser?.role == UserRole.PARENT) {
            selectedParentChild
        } else {
            loggedInStudentRecord
        }
        val readingSchoolCode = schoolConfig.schoolId.ifBlank { "default_school" }
        val readingStudentId = activeReadingStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" }
            ?: currentUser?.id?.ifBlank { "guest_student" }
            ?: "guest_student"
        val readingStudentName = activeReadingStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل القراءة" }
            ?: currentUser?.fullName?.ifBlank { "بطل القراءة" }
            ?: "بطل القراءة"

        val readingValidStudentIds = remember(allStudents) {
            allStudents.map { it.id.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        val readingExcludedStaffIds = remember(allAccounts) {
            allAccounts
                .filter { it.role == UserRole.ADMIN || it.role == UserRole.TEACHER || it.isBusDriverAccount }
                .flatMap { listOf(it.id.trim(), it.username.trim()) }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        val readingExcludedStaffNames = remember(allAccounts) {
            allAccounts
                .filter { it.role == UserRole.ADMIN || it.role == UserRole.TEACHER || it.isBusDriverAccount }
                .map { it.fullName.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        val isReadingStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && activeReadingStudent != null))

        com.example.reading.ReadingOasisScreen(
            schoolCode = readingSchoolCode,
            studentId = readingStudentId,
            studentName = readingStudentName,
            studentGrade = activeReadingStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isReadingStudentParticipant,
            validStudentIds = readingValidStudentIds,
            excludedStaffIds = readingExcludedStaffIds,
            excludedStaffNames = readingExcludedStaffNames,
            startDirectlyInLeaderboard = readingOasisStartInLeaderboard,
            oasesConfig = schoolConfig.oasesConfig,
            onClose = {
                showReadingOasisOverlay = false
                readingOasisStartInLeaderboard = false
            }
        )
        return
    }

    if (showMathOasisOverlay) {
        val activeMathStudent = if (currentUser?.role == UserRole.PARENT) {
            selectedParentChild
        } else {
            loggedInStudentRecord
        }
        val mathSchoolCode = schoolConfig.schoolId.ifBlank { "default_school" }
        val mathStudentId = activeMathStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" }
            ?: currentUser?.id?.ifBlank { "guest_student" }
            ?: "guest_student"
        val mathStudentName = activeMathStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل الرياضيات" }
            ?: currentUser?.fullName?.ifBlank { "بطل الرياضيات" }
            ?: "بطل الرياضيات"

        val isMathStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && activeMathStudent != null))

        com.example.mathoasis.MathOasisScreen(
            schoolCode = mathSchoolCode,
            studentId = mathStudentId,
            studentName = mathStudentName,
            studentGrade = activeMathStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isMathStudentParticipant,
            onClose = { showMathOasisOverlay = false }
        )
        return
    }

    if (showQuranOasisOverlay) {
        val activeQuranStudent = if (currentUser?.role == UserRole.PARENT) {
            selectedParentChild
        } else {
            loggedInStudentRecord
        }
        val quranSchoolCode = schoolConfig.schoolId.ifBlank { "default_school" }
        val quranStudentId = activeQuranStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" }
            ?: currentUser?.id?.ifBlank { "guest_student" }
            ?: "guest_student"
        val quranStudentName = activeQuranStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل القرآن" }
            ?: currentUser?.fullName?.ifBlank { "بطل القرآن" }
            ?: "بطل القرآن"

        val isQuranStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && activeQuranStudent != null))

        com.example.quranoasis.QuranOasisNavHost(
            schoolCode = quranSchoolCode,
            studentId = quranStudentId,
            studentName = quranStudentName,
            studentGrade = activeQuranStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isQuranStudentParticipant,
            isDarkMode = isDarkMode,
            onClose = { showQuranOasisOverlay = false }
        )
        return
    }

    if (showEnglishOasisOverlay) {
        val activeEnglishStudent = if (currentUser?.role == UserRole.PARENT) {
            selectedParentChild
        } else {
            loggedInStudentRecord
        }
        val englishSchoolCode = schoolConfig.schoolId.ifBlank { "default_school" }
        val englishStudentId = activeEnglishStudent?.id?.ifBlank { currentUser?.id ?: "guest_student" }
            ?: currentUser?.id?.ifBlank { "guest_student" }
            ?: "guest_student"
        val englishStudentName = activeEnglishStudent?.studentName?.ifBlank { currentUser?.fullName ?: "بطل الإنكليزية" }
            ?: currentUser?.fullName?.ifBlank { "بطل الإنكليزية" }
            ?: "بطل الإنكليزية"

        val isEnglishStudentParticipant = currentUser != null &&
            !currentUser!!.isBusDriverAccount &&
            (currentUser!!.role == UserRole.STUDENT || (currentUser!!.role == UserRole.PARENT && activeEnglishStudent != null))

        com.example.englishoasis.EnglishOasisNavHost(
            schoolCode = englishSchoolCode,
            studentId = englishStudentId,
            studentName = englishStudentName,
            studentGrade = activeEnglishStudent?.gradeClass.orEmpty(),
            isStudentParticipant = isEnglishStudentParticipant,
            isDarkMode = isDarkMode,
            onClose = { showEnglishOasisOverlay = false }
        )
        return
    }

    activeLiveAudioRoom?.let { liveRoomToJoin ->
        com.example.livebroadcast.LiveAudioBroadcastRoomScreen(
            initialRoom = liveRoomToJoin,
            viewModel = viewModel,
            onExitRoom = { activeLiveAudioRoom = null }
        )
        return
    }

    if (showSmartWelcomeHub && currentUser != null) {
        val activeUserForHub = currentUser!!
        BackHandler {
            viewModel.dismissSmartWelcomeHubToClassic()
        }
        SmartWelcomeHubScreen(
            currentUser = activeUserForHub,
            schoolName = schoolConfig.schoolName,
            presenceSummary = platformPresenceSummary,
            canManageCanteen = canManageCanteen,
            isStudentSubscribedToTransport = isStudentSubscribedToTransport,
            isSmartHubPinned = userInterfacePreferences.isSmartHubDefault,
            onOpenReadingOasis = {
                if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.readingOasisEnabled) {
                    readingOasisStartInLeaderboard = false
                    showReadingOasisOverlay = true
                } else {
                    viewModel.showToastAlert("الواحات التعليمية مخصّصة للمرحلة الابتدائية فقط", isSuccess = false)
                }
            },
            onOpenQuranOasis = { if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.quranOasisEnabled) showQuranOasisOverlay = true else viewModel.showToastAlert("الواحات التعليمية مخصّصة للمرحلة الابتدائية فقط", isSuccess = false) },
            onOpenMathOasis = { if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.mathOasisEnabled) showMathOasisOverlay = true else viewModel.showToastAlert("الواحات التعليمية مخصّصة للمرحلة الابتدائية فقط", isSuccess = false) },
            onOpenEnglishOasis = { if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.englishOasisEnabled) showEnglishOasisOverlay = true else viewModel.showToastAlert("الواحات التعليمية مخصّصة للمرحلة الابتدائية فقط", isSuccess = false) },
            oasesConfig = if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY) schoolConfig.oasesConfig else com.example.model.SchoolOasesConfig(false, false, false, false),
            onNavigateSection = { targetSection ->
                viewModel.markWelcomeHubSeenAndNavigate {
                    viewModel.navigateToSection(targetSection)
                }
            },
            onOpenSmartAdvisor = {
                viewModel.markWelcomeHubSeenAndNavigate {
                    viewModel.navigateToSection(AppSection.DASHBOARD)
                    viewModel.openAiSchoolAdvisor(0)
                }
            },
            onOpenManagementCenter = {
                viewModel.markWelcomeHubSeenAndNavigate {
                    viewModel.navigateToSection(AppSection.DASHBOARD)
                    viewModel.openMinistryExecutiveSuite(0)
                }
            },
            onOpenLivePresence = {
                viewModel.refreshActivePresenceNow(isManual = true)
                showPresenceSheetFromWelcomeHub = true
            },
            onOpenCanteenPos = {
                viewModel.markWelcomeHubSeenAndNavigate {
                    showCanteenPosDialogFromDrawer = true
                }
            },
            onOpenStudentWallet = {
                viewModel.markWelcomeHubSeenAndNavigate {
                    showStudentWalletDialogFromDrawer = true
                }
            },
            onOpenNotifications = {
                viewModel.markWelcomeHubSeenAndNavigate {
                    showNotificationsSheet = true
                    viewModel.markAllNotificationsRead()
                }
            },
            onTogglePinAsDefault = { enabled ->
                viewModel.setSmartWelcomeHubAsDefaultHome(enabled)
            },
            onGoToClassicHome = {
                viewModel.dismissSmartWelcomeHubToClassic()
            }
        )
        if (showPresenceSheetFromWelcomeHub && activeUserForHub.role == UserRole.ADMIN) {
            com.example.ui.components.RealTimePresenceBottomSheet(
                summary = platformPresenceSummary,
                onRefreshNow = { viewModel.refreshActivePresenceNow(isManual = true) },
                onDismiss = { showPresenceSheetFromWelcomeHub = false }
            )
        }
        pendingUrgentInvite?.let { (invite, targetRoom) ->
            com.example.livebroadcast.UrgentBroadcastInviteOverlayDialog(
                invite = invite,
                onJoinNow = {
                    dismissedUrgentInviteIds.add(invite.id)
                    pendingUrgentInvite = null
                    enterLiveAudioRoomGuarded(targetRoom)
                },
                onDismiss = {
                    dismissedUrgentInviteIds.add(invite.id)
                    pendingUrgentInvite = null
                }
            )
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isSideDrawerEnabled,
        drawerContent = {
            if (isSideDrawerEnabled) {
                val academicGroupSections = remember(currentUser, schoolConfig.schoolType, featureSettings, canManageTransport) {
                    buildList {
                        add(AppSection.DASHBOARD to Icons.Filled.Dashboard)
                        if (currentUser?.role == UserRole.STUDENT || currentUser?.role == UserRole.PARENT) {
                            add(AppSection.STUDENT_PERSONAL_PROFILE to Icons.Filled.AccountBox)
                        }
                        if (currentUser?.role == UserRole.ADMIN || currentUser?.role == UserRole.TEACHER) {
                            add(AppSection.LIVE_OPERATIONS_RADAR to Icons.Filled.FactCheck)
                        }
                        if (currentUser?.role == UserRole.TEACHER) {
                            add(AppSection.STAFF_SELF_ATTENDANCE to Icons.Filled.Fingerprint)
                        }
                        if (currentUser?.role == UserRole.ADMIN) {
                            add(AppSection.GATE_LIVE_MONITOR to Icons.Filled.Visibility)
                add(AppSection.STAFF_ATTENDANCE_ADMIN to Icons.Filled.Fingerprint)
                        }
                        add(AppSection.ATTENDANCE to Icons.Filled.HowToReg)
                        val canSeeTransportDrawer = when (currentUser?.role) {
                            UserRole.ADMIN -> true
                            UserRole.TEACHER -> canManageTransport
                            UserRole.STUDENT, UserRole.PARENT -> featureSettings.busTrackingEnabled || schoolConfig.schoolType == SchoolType.PRIVATE
                            else -> false
                        }
                        if (canSeeTransportDrawer) {
                            add(AppSection.SCHOOL_TRANSPORT to Icons.Filled.DirectionsBus)
                        }
                        add(AppSection.STUDENT_COMPREHENSIVE_ARCHIVE to Icons.Filled.FolderShared)
                        add(AppSection.SCHEDULE_HOMEWORK to Icons.Filled.CalendarMonth)
                        add(AppSection.CURRICULUM_BOOKS to Icons.Filled.AutoStories)
                        add(AppSection.SMART_CURRICULUM_PLAN to Icons.Filled.Timeline)
                        add(AppSection.EXAMS_GRADES to Icons.Filled.Assessment)
                        if (currentUser?.role == UserRole.TEACHER || currentUser?.role == UserRole.ADMIN) {
                            add(AppSection.EXAM_QUESTIONS_GENERATOR to Icons.Filled.Description)
                        }
                        if (currentUser?.role != UserRole.STUDENT && currentUser?.role != UserRole.PARENT) {
                            add(AppSection.RESULTS_ISSUANCE to Icons.Filled.WorkspacePremium)
                        }
                    }
                }
                val communityGroupSections = remember(schoolConfig.schoolType, featureSettings, currentUser) {
                    buildList {
                        if (featureSettings.studentActivitiesEnabled) {
                            add(AppSection.STUDENT_ACTIVITIES to StudentActivitiesLinearVector)
                        }
                        if (featureSettings.honorRollEnabled) {
                            add(AppSection.HONOR_ROLL to Icons.Filled.EmojiEvents)
                        }
                        add(AppSection.TEACHER_EVALUATION to Icons.Filled.Star)
                        add(AppSection.REPORTS_CHAT to Icons.Filled.Forum)
                        add(AppSection.LIVE_AUDIO_BROADCAST to Icons.Filled.Podcasts)
                        if (currentUser?.role != UserRole.STUDENT) {
                            add(AppSection.CLASSROOM_LIVE_VIDEO to Icons.Filled.Videocam)
                        }
                        if (featureSettings.eventsGalleryEnabled) {
                            add(AppSection.EVENTS_NEWS to Icons.Filled.PhotoLibrary)
                        }
                        if (schoolConfig.schoolType == SchoolType.PRIVATE &&
                            featureSettings.tuitionEnabled &&
                            currentUser?.role != UserRole.TEACHER
                        ) {
                            add(AppSection.TUITION_FEES to Icons.Filled.AccountBalanceWallet)
                        }
                    }
                }

                ModalDrawerSheet(
                    drawerContainerColor = if (isDarkMode) Color(0xFF0F172A) else Color.White,
                    drawerContentColor = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                    drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                    modifier = Modifier.width(308.dp)
                ) {
                    val drawerBg = if (isDarkMode) Color(0xFF0F172A) else Color.White
                    val headerCardBg = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFF8FAFC)
                    val headerBorderColor = if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                    val primaryTextColor = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                    val secondaryTextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(drawerBg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // ب) رأس القائمة الجانبية ثلاثي الأبعاد المتموج (3D Emerald-to-Navy Wave Drawer Header)
                            val drawerHeaderWaveShape = remember {
                                GenericShape { size, _ ->
                                    val w = size.width
                                    val h = size.height
                                    val waveDepth = (h * 0.14f).coerceIn(10f, 18f)
                                    moveTo(0f, 0f)
                                    lineTo(w, 0f)
                                    lineTo(w, h - waveDepth)
                                    quadraticBezierTo(w * 0.5f, h + waveDepth * 0.75f, 0f, h - waveDepth * 0.75f)
                                    close()
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = drawerHeaderWaveShape,
                                        ambientColor = Color(0xFF059669).copy(alpha = 0.28f),
                                        spotColor = Color(0xFF0F3D5E).copy(alpha = 0.32f)
                                    )
                                    .clip(drawerHeaderWaveShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF059669),
                                                Color(0xFF047857),
                                                Color(0xFF0F3D5E)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White,
                                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFA7F3D0)),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Base64AvatarImage(
                                                base64Data = currentUser?.photoBase64?.ifBlank { schoolConfig.logoBase64 }.orEmpty(),
                                                fallbackIcon = Icons.Filled.School,
                                                contentDescription = schoolConfig.schoolName,
                                                size = 44.dp,
                                                tint = Color(0xFF059669)
                                            )
                                        }
                                    }

                                    val userFullName = currentUser?.fullName?.trim().orEmpty()
                                    val userRoleTitle = currentUser?.role?.arabicTitle?.trim().orEmpty()
                                    val displayUserName = userFullName.ifBlank { userRoleTitle }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = displayUserName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color.White.copy(alpha = 0.20f),
                                                border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = userRoleTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = schoolConfig.schoolName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontSize = 11.5.sp,
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .clickable { coroutineScope.launch { drawerState.close() } }
                                            .testTag("drawer_close_btn"),
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.20f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "إغلاق القائمة الجانبية",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // ج) تنظيم العناصر في مجموعات نظيفة بدون صناديق أو إطارات صفراء
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // المجموعة الأولى: الأقسام التعليمية
                                item(key = "drawer_pro_membership_badge") {
                                    com.example.ui.components.DrawerProMembershipCard(expiryDate = schoolConfig.subscriptionExpiryDate, isDarkMode = isDarkMode, schoolName = schoolConfig.schoolName, isAdmin = currentUser?.role == com.example.model.UserRole.ADMIN, isOfficiallyActivated = schoolConfig.isSchoolOfficiallyActivated)
                                }
                                item(key = "drawer_group_academic") {
                                    LuxuryDrawerGroupCard(
                                        groupTitle = "الأقسام التعليمية",
                                        isDarkMode = isDarkMode
                                    ) {
                                        academicGroupSections.forEach { (section, icon) ->
                                            LuxuryDrawerMenuItem(
                                                title = section.arabicTitle,
                                                subtitle = when (section) {
                                                    AppSection.LIVE_OPERATIONS_RADAR ->
                                                        "إحصائية اليوم لحضور الطلبة وحركة بوابة المدرسة"
                                                    AppSection.GATE_LIVE_MONITOR ->
                                                        "رصد لحظي لدخول وانصراف الطلبة والكادر من بوابة مدرستي"
                                                    AppSection.STUDENT_COMPREHENSIVE_ARCHIVE ->
                                                        "تقارير الأداء، المواظبة، والنتائج الشهرية والسنوية"
                                                    AppSection.CURRICULUM_BOOKS ->
                                                        "المناهج العراقية الرسمية وقارئ الكتب المدمج"
                                                    AppSection.SMART_CURRICULUM_PLAN ->
                                                        "الخطة الدراسية السنوية والمنهج الذكي ومتابعة الإنجاز"
                                                    AppSection.EXAM_QUESTIONS_GENERATOR ->
                                                        "إعداد وتنسيق وتصدير ورقة الأسئلة الامتحانية (PDF)"
                                                    else -> null
                                                },
                                                icon = icon,
                                                selected = activeSection == section,
                                                isDarkMode = isDarkMode,
                                                statusDotColor = null,
                                                testTag = "drawer_nav_${section.name}",
                                                onClick = {
                                                    viewModel.navigateToSection(section)
                                                    coroutineScope.launch { drawerState.close() }
                                                }
                                            )
                                        }
                                        if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.readingOasisEnabled) {
                                            LuxuryDrawerMenuItem(
                                                title = "واحة القراءة الذكية",
                                                subtitle = "تعلّم القراءة والكتابة بالصوت والصورة (الطريقة المقطعية)",
                                                icon = Icons.Filled.MenuBook,
                                                selected = showReadingOasisOverlay,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_reading_oasis_button",
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    readingOasisStartInLeaderboard = false
                                                    showReadingOasisOverlay = true
                                                }
                                            )
                                        }
                                        if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.mathOasisEnabled) {
                                            LuxuryDrawerMenuItem(
                                                title = "واحة الرياضيات الذكية",
                                                subtitle = "خريطة الجزر التفاعلية للأرقام والحساب والألغاز",
                                                icon = Icons.Rounded.Calculate,
                                                selected = showMathOasisOverlay,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_math_oasis_button",
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    showMathOasisOverlay = true
                                                }
                                            )
                                        }
                                        if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.quranOasisEnabled) {
                                            LuxuryDrawerMenuItem(
                                                title = "واحة القرآن الكريم والآداب",
                                                subtitle = "المصحف المعلّم، الأدعية اليومية، والأخلاق الجميلة",
                                                icon = Icons.Filled.AutoStories,
                                                selected = showQuranOasisOverlay,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_quran_oasis_button",
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    showQuranOasisOverlay = true
                                                }
                                            )
                                        }
                                        if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.englishOasisEnabled) {
                                            LuxuryDrawerMenuItem(
                                                title = "واحة تعلّم الإنكليزية",
                                                subtitle = "مختبر الحروف، ساحة الألعاب التفاعلية، الكلمات، وبِيبو",
                                                icon = Icons.Filled.Translate,
                                                selected = showEnglishOasisOverlay,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_english_oasis_button",
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    showEnglishOasisOverlay = true
                                                }
                                            )
                                        }
                                        LuxuryDrawerMenuItem(
                                            title = "طلبات الإجازة الإلكترونية",
                                            subtitle = if (pendingLeaveRequestsCount > 0) {
                                                "طلبات قيد المراجعة: $pendingLeaveRequestsCount (مفهرسة بالصفوف)"
                                            } else {
                                                "سجل الإجازات المفهرس حسب الصفوف والحالة"
                                            },
                                            icon = Icons.Filled.EventNote,
                                            selected = showIndexedLeaveRequestsModal,
                                            isDarkMode = isDarkMode,
                                            statusDotColor = if (pendingLeaveRequestsCount > 0) DangerRed else null,
                                            testTag = "drawer_leave_requests_modal_button",
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                                viewModel.openIndexedLeaveRequestsModal()
                                            }
                                        )
                                    }
                                }

                                // المجموعة الثانية: المجتمع والتواصل
                                item(key = "drawer_group_community") {
                                    LuxuryDrawerGroupCard(
                                        groupTitle = "المجتمع والتواصل",
                                        isDarkMode = isDarkMode
                                    ) {
                                        communityGroupSections.forEach { (section, icon) ->
                                            LuxuryDrawerMenuItem(
                                                title = section.arabicTitle,
                                                icon = icon,
                                                selected = activeSection == section,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_nav_${section.name}",
                                                onClick = {
                                                    viewModel.navigateToSection(section)
                                                    coroutineScope.launch { drawerState.close() }
                                                }
                                            )
                                        }
                                    }
                                }

                                // قسم محفظة وحانوت المدرسة الذكي (للمدير، المعلم المخول، ولي الأمر، والطالب)
                                if (canManageCanteen || currentUser?.role == UserRole.PARENT || currentUser?.role == UserRole.STUDENT) {
                                    item(key = "drawer_group_canteen_wallet") {
                                        LuxuryDrawerGroupCard(
                                            groupTitle = "محفظة وحانوت المدرسة",
                                            isDarkMode = isDarkMode
                                        ) {
                                            if (canManageCanteen) {
                                                LuxuryDrawerMenuItem(
                                                    title = "محفظة وحانوت المدرسة",
                                                    subtitle = "نظام كاشير الحانوت الذكية وشحن الرصيد",
                                                    icon = Icons.Filled.Storefront,
                                                    selected = showCanteenPosDialogFromDrawer,
                                                    isDarkMode = isDarkMode,
                                                    testTag = "drawer_canteen_pos_wallet_button",
                                                    onClick = {
                                                        coroutineScope.launch { drawerState.close() }
                                                        showCanteenPosDialogFromDrawer = true
                                                    }
                                                )
                                            } else {
                                                LuxuryDrawerMenuItem(
                                                    title = "محفظتي والحانوت",
                                                    subtitle = "محفظة الطالب الذكية وسجل الحركات والحد اليومي",
                                                    icon = Icons.Filled.AccountBalanceWallet,
                                                    selected = showStudentWalletDialogFromDrawer,
                                                    isDarkMode = isDarkMode,
                                                    testTag = "drawer_student_canteen_wallet_button",
                                                    onClick = {
                                                        coroutineScope.launch { drawerState.close() }
                                                        showStudentWalletDialogFromDrawer = true
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // المجموعة الثالثة: أدوات الإدارة السريعة (للمدير)
                                if (currentUser?.role == UserRole.ADMIN) {
                                    item(key = "drawer_group_admin_tools") {
                                        val hasActiveUrgent = schoolConfig.urgentAlert.isActive &&
                                            schoolConfig.urgentAlert.message.isNotBlank()
                                        LuxuryDrawerGroupCard(
                                            groupTitle = "أدوات الإدارة السريعة",
                                            isDarkMode = isDarkMode
                                        ) {
                                            LuxuryDrawerMenuItem(
                                                title = "بث تنبيه عاجل",
                                                subtitle = if (hasActiveUrgent) "تنبيه عاجل مفعّل حالياً" else "نشر أو إيقاف تنبيه للمدرسة",
                                                icon = Icons.Filled.Campaign,
                                                selected = hasActiveUrgent,
                                                isDarkMode = isDarkMode,
                                                statusDotColor = if (hasActiveUrgent) DangerRed else null,
                                                testTag = "drawer_urgent_school_alert_button",
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    viewModel.openUrgentSchoolAlertModal()
                                                }
                                            )
                                            LuxuryDrawerMenuItem(
                                                title = "إدارة العطل الرسمية",
                                                subtitle = "العطل الأسبوعية والرسمية وتوثيق السجل",
                                                icon = Icons.Filled.EventAvailable,
                                                selected = false,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_holidays_management_button",
                                                onClick = {
                                                    coroutineScope.launch { drawerState.close() }
                                                    viewModel.openHolidaysManagementModal()
                                                }
                                            )
                                            LuxuryDrawerMenuItem(
                                                title = "إدارة الواحات التعليمية",
                                                subtitle = "تفعيل وإيقاف الواحات الأربع في المدرسة",
                                                icon = Icons.Filled.Tune,
                                                selected = activeSection == AppSection.SETTINGS,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_school_oases_control_button",
                                                onClick = {
                                                    viewModel.navigateToSection(AppSection.SETTINGS)
                                                    coroutineScope.launch { drawerState.close() }
                                                }
                                            )
                                            LuxuryDrawerMenuItem(
                                                title = AppSection.ADMIN_ACCOUNTS.arabicTitle,
                                                subtitle = "إدارة الأساتذة والطلبة وأولياء الأمور",
                                                icon = Icons.Filled.ManageAccounts,
                                                selected = activeSection == AppSection.ADMIN_ACCOUNTS,
                                                isDarkMode = isDarkMode,
                                                testTag = "drawer_nav_${AppSection.ADMIN_ACCOUNTS.name}",
                                                onClick = {
                                                    viewModel.navigateToSection(AppSection.ADMIN_ACCOUNTS)
                                                    coroutineScope.launch { drawerState.close() }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // د) تذييل القائمة الجانبية (Sticky Drawer Footer)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = headerBorderColor)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isSettingsSelected = activeSection == AppSection.SETTINGS
                                    // زر الإعدادات الكبسولي
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                viewModel.navigateToSection(AppSection.SETTINGS)
                                                coroutineScope.launch { drawerState.close() }
                                            }
                                            .testTag("drawer_nav_${AppSection.SETTINGS.name}"),
                                        shape = RoundedCornerShape(50),
                                        color = if (isSettingsSelected) {
                                            if (isDarkMode) Color(0xFF065F46).copy(alpha = 0.40f) else Color(0xFFECFDF5)
                                        } else {
                                            headerCardBg
                                        },
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (isSettingsSelected) Color(0xFF059669).copy(alpha = 0.45f)
                                            else headerBorderColor
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = "الإعدادات",
                                                tint = if (isSettingsSelected) Color(0xFF059669) else secondaryTextColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "الإعدادات",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSettingsSelected) {
                                                    if (isDarkMode) Color(0xFFA7F3D0) else Color(0xFF065F46)
                                                } else {
                                                    primaryTextColor
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // زر تسجيل الخروج الكبسولي
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                coroutineScope.launch { drawerState.close() }
                                                viewModel.logout()
                                            }
                                            .testTag("drawer_logout_btn"),
                                        shape = RoundedCornerShape(50),
                                        color = if (isDarkMode) Color(0xFF7F1D1D).copy(alpha = 0.30f) else Color(0xFFFEF2F2),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            Color(0xFFEF4444).copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = "تسجيل الخروج",
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "تسجيل الخروج",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                com.example.ui.components.DrawerAppVersionFooterBadge(isDarkMode = isDarkMode, onCloseDrawer = { coroutineScope.launch { drawerState.close() } })
                            }
                        }
                    }
                }
            }
        }
    ) {
        SoftWaveMeshBackground(isDarkMode = isDarkMode) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .statusBarsPadding()
                ) {
                    // Main Header Bar (3D Action Icons + Rose Logout Capsule on Left, User Profile + School Name on Right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Right side (in RTL): Hamburger Menu + Avatar (42.dp un-squished circle) + User Name & School Name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        ) {
                            if (isSideDrawerEnabled) {
                                Surface(
                                    onClick = {
                                        coroutineScope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (isDarkMode) Color(0xFF1E293B) else Color(0xFFE6F7F0),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isDarkMode) Color(0xFF334155) else Color.White
                                    ),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .requiredSize(34.dp)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .testTag("top_hamburger_menu_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Menu,
                                            contentDescription = "القائمة الجانبية السريعة",
                                            tint = if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF064E3B) else Color(0xFFD1FAE5),
                                border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .requiredSize(42.dp)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Base64AvatarImage(
                                        base64Data = currentUser?.photoBase64?.ifBlank { schoolConfig.logoBase64 }
                                            ?: schoolConfig.logoBase64,
                                        fallbackIcon = Icons.Filled.Person,
                                        contentDescription = currentUser?.fullName ?: schoolConfig.schoolName,
                                        size = 38.dp,
                                        tint = if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                val headerDisplayName = currentUser?.fullName?.ifBlank { "المدير" }
                                    ?: "المدير"
                                Text(
                                    text = headerDisplayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDarkMode) Color.White else Color(0xFF0F172A),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .requiredSize(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669))
                                    )
                                    Text(
                                        text = schoolConfig.schoolName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Left side (in RTL): 3 Circular 3D Buttons + Soft Rose Logout Capsule
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 1) Notification Bell (32.dp 3D white circle, navy icon)
                            Surface(
                                onClick = {
                                    showNotificationsSheet = true
                                    viewModel.markAllNotificationsRead()
                                },
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF1E293B) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .requiredSize(32.dp)
                                    .aspectRatio(1f)
                                    .testTag("top_notifications_bell")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge(
                                                    containerColor = DangerRed,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(
                                                        text = "$unreadCount",
                                                        fontSize = 8.sp,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Notifications,
                                            contentDescription = "مركز الإشعارات الفورية",
                                            tint = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF0F3D5E),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            // 2) Dark / Light Mode Toggle (32.dp 3D white circle, emerald crescent icon)
                            Surface(
                                onClick = { viewModel.toggleDarkMode() },
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF1E293B) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .requiredSize(32.dp)
                                    .aspectRatio(1f)
                                    .testTag("top_theme_toggle")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = "الوضع الليلي والنهاري",
                                        tint = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // 3) Settings Shortcut (32.dp 3D white circle, navy gear icon)
                            Surface(
                                onClick = { viewModel.navigateToSection(AppSection.SETTINGS) },
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF1E293B) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .requiredSize(32.dp)
                                    .aspectRatio(1f)
                                    .testTag("top_settings_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "الإعدادات",
                                        tint = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF0F3D5E),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // 4) Soft Rose Capsule Logout Button ("خروج [->")
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDarkMode) DangerRed.copy(alpha = 0.24f) else Color(0xFFFFE4E6),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDarkMode) Color(0xFFFCA5A5).copy(alpha = 0.45f) else Color(0xFFFECDD3)
                                ),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { viewModel.logout() }
                                    .testTag("top_logout_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "تسجيل الخروج",
                                        tint = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                                        modifier = Modifier.size(13.5.dp)
                                    )
                                    Text(
                                        text = "خروج",
                                        color = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable 3D Section Capsule Tabs Strip (with Graphical Icons + Titles)
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(allSections, key = { it.first.name }) { (section, icon) ->
                            val selected = activeSection == section
                            val pillIcon = if (section == AppSection.DASHBOARD) Icons.Filled.GridView else icon
                            val pillContentColor = when {
                                selected -> Color.White
                                isDarkMode -> Color(0xFFE2E8F0)
                                else -> Color(0xFF0F172A)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) Color.Transparent else if (isDarkMode) Color(0xFF1E293B) else Color.White,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    when {
                                        selected -> Color(0xFF10B981)
                                        isDarkMode -> Color(0xFF334155)
                                        else -> Color(0xFFE2E8F0)
                                    }
                                ),
                                shadowElevation = if (selected) 6.dp else 3.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { viewModel.navigateToSection(section) }
                                    .testTag("nav_pill_${section.name}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .then(
                                            if (selected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF059669), Color(0xFF047857))
                                                    )
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = pillIcon,
                                        contentDescription = section.arabicTitle,
                                        tint = pillContentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = section.arabicTitle,
                                        color = pillContentColor,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                // 3D Rounded White Bottom Navigation Bar with Graphical Icons, vertical dividers & glowing mint active indicator
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            ambientColor = Color(0xFF059669).copy(alpha = 0.22f),
                            spotColor = Color(0xFF0F3D5E).copy(alpha = 0.25f)
                        ),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = if (isDarkMode) Color(0xFF0F172A) else Color.White,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isDarkMode) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bottomNavItems.forEachIndexed { index, (section, icon) ->
                            val selected = activeSection == section
                            val activeBg = if (isDarkMode) {
                                Color(0xFF059669).copy(alpha = 0.25f)
                            } else {
                                Color(0xFFD1FAE5)
                            }
                            val textTint = when {
                                selected -> if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857)
                                isDarkMode -> Color(0xFFCBD5E1)
                                else -> Color(0xFF1E293B)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) activeBg else Color.Transparent)
                                    .clickable { viewModel.navigateToSection(section) }
                                    .testTag("bottom_nav_${section.name}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 7.dp, bottom = 6.dp, start = 2.dp, end = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = section.arabicTitle,
                                        tint = textTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = section.arabicTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = textTint,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Bottom thick emerald indicator bar on active tab
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (selected) Color(0xFF059669) else Color.Transparent
                                            )
                                    )
                                }
                            }

                            if (index < bottomNavItems.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(32.dp)
                                        .background(
                                            if (isDarkMode) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // 1) شريط تعميم المطور (تعميم المنصة) المستقل — أسفل الهيدر (شريط الأقسام العلوي) وأعلى قسم الترحيب وبقية الصفحات بكامل عرض الشاشة
                val activeTopDevBroadcast = remember(
                    developerBroadcasts,
                    dismissedBroadcastIds,
                    schoolConfig.schoolId,
                    currentUser?.role
                ) {
                    developerBroadcasts.firstOrNull { bc ->
                        bc.matchesAudience(schoolConfig.schoolId, currentUser?.role) &&
                            bc.dismissalFingerprint !in dismissedBroadcastIds
                    }
                }
                val occasionDismissFingerprint = remember(
                    occasionThemeConfig.effectiveTitle,
                    occasionThemeConfig.effectiveBannerText,
                    occasionThemeConfig.updatedAt
                ) {
                    val t = occasionThemeConfig.effectiveTitle.trim()
                    val b = occasionThemeConfig.effectiveBannerText.trim()
                    val u = occasionThemeConfig.updatedAt.trim()
                    "occasionfp_${t.hashCode()}_${b.hashCode()}_${u.hashCode()}_${t.length}_${b.length}"
                }
                val showTopOccasionBroadcast = occasionThemeConfig.isActive &&
                    (occasionThemeConfig.effectiveTitle.isNotBlank() || occasionThemeConfig.effectiveBannerText.isNotBlank()) &&
                    occasionDismissFingerprint !in dismissedBroadcastIds

                if (activeTopDevBroadcast != null || showTopOccasionBroadcast) {
                    val topPlatformTitle = activeTopDevBroadcast?.title?.ifBlank { "تعميم المنصة" }
                        ?: occasionThemeConfig.effectiveTitle.ifBlank { "تعميم المنصة" }
                    val topPlatformMessage = activeTopDevBroadcast?.message?.ifBlank { activeTopDevBroadcast.title }
                        ?: occasionThemeConfig.effectiveBannerText.ifBlank { occasionThemeConfig.effectiveTitle }
                    val topPlatformDate = if (activeTopDevBroadcast != null) {
                        formatCleanDate(activeTopDevBroadcast.updatedAt.ifBlank { activeTopDevBroadcast.createdAt })
                    } else {
                        formatCleanDate(occasionThemeConfig.updatedAt)
                    }
                    val topPlatformIconKey = if (activeTopDevBroadcast != null) {
                        OccasionIconKey.fromKey(activeTopDevBroadcast.iconKey)
                    } else {
                        occasionThemeConfig.resolvedIconKey
                    }
                    val topPlatformFingerprint = activeTopDevBroadcast?.dismissalFingerprint ?: occasionDismissFingerprint

                    DeveloperSystemBroadcastBanner(
                        title = topPlatformTitle,
                        subtitle = topPlatformMessage,
                        badgeText = "تعميم المنصة",
                        dateText = topPlatformDate,
                        iconKey = topPlatformIconKey,
                        illustrationType = topPlatformIconKey.toThreeDIllustrationType(),
                        dockedUnderHeroWave = false,
                        onDismiss = {
                            viewModel.dismissDeveloperBroadcastForAdmin(topPlatformFingerprint)
                        }
                    )
                }

                // Admin 14-day Subscription Expiry Warning Banner (developer broadcast is already rendered independently above)
                if (currentUser?.role == UserRole.ADMIN) {
                    DeveloperTrialAndGraceBanner()
                }
                if (currentUser?.role == UserRole.ADMIN && activeSection != AppSection.DASHBOARD) {
                    AdminSubscriptionAndBroadcastBanner(
                        schoolConfig = schoolConfig,
                        developerBroadcasts = developerBroadcasts,
                        dismissedBroadcastIds = dismissedBroadcastIds,
                        showDeveloperBroadcast = false,
                        onDismissBroadcast = { bcId ->
                            viewModel.dismissDeveloperBroadcastForAdmin(bcId)
                        }
                    )
                }

                // Compact Calm Single-Row Top Bar for Parent & Student Accounts
                if (currentUser?.role == UserRole.PARENT && parentChildren.isNotEmpty()) {
                    ParentMultiChildSwitcherBar(
                        children = parentChildren,
                        selectedStudent = selectedParentChild,
                        onSelectStudent = { stuId -> viewModel.selectParentChild(stuId) },
                        onOpenStudentIdCard = { stu -> idCardDialogStudent = stu },
                        isParentRole = true,
                        showDigitalIdButton = featureSettings.qrAttendanceEnabled
                    )
                } else if (currentUser?.role == UserRole.STUDENT && loggedInStudentRecord != null) {
                    ParentMultiChildSwitcherBar(
                        children = listOf(loggedInStudentRecord),
                        selectedStudent = loggedInStudentRecord,
                        onSelectStudent = {},
                        onOpenStudentIdCard = { stu -> idCardDialogStudent = stu },
                        isParentRole = false,
                        showDigitalIdButton = featureSettings.qrAttendanceEnabled
                    )
                }

                // Instant Alert Banner when a new notification arrives (hidden if toastAlert is active to prevent stacking)
                AnimatedVisibility(visible = latestBannerAlert != null && toastAlert == null) {
                    val alert = latestBannerAlert
                    if (alert != null) {
                        var bannerDragX by remember(alert.id) { mutableFloatStateOf(0f) }
                        var bannerDragY by remember(alert.id) { mutableFloatStateOf(0f) }
                        val animBannerX by animateFloatAsState(
                            targetValue = bannerDragX,
                            animationSpec = tween(durationMillis = 120),
                            label = "banner_drag_x"
                        )
                        val animBannerY by animateFloatAsState(
                            targetValue = bannerDragY,
                            animationSpec = tween(durationMillis = 120),
                            label = "banner_drag_y"
                        )
                        val cleanAlertTitle = com.example.util.InputSanitizer.stripEmojis(alert.title)
                        val cleanAlertBody = com.example.util.InputSanitizer.stripEmojis(alert.body)
                        val isSecretSuggestion = cleanAlertTitle.contains("صندوق المقترحات") || cleanAlertTitle.contains("سرية")
                        val isWarningAlert = alert.type == NotificationType.ATTENDANCE || alert.type == NotificationType.REPORT
                        val bannerBg = if (isWarningAlert) Color(0xFFFDE8E8) else Color(0xFFECFDF5)
                        val bannerBorder = if (isWarningAlert) Color(0xFFF8B4B4) else Color(0xFFA7F3D0)
                        val bannerText = if (isWarningAlert) Color(0xFF9B1C1C) else Color(0xFF065F46)

                        Surface(
                            color = bannerBg,
                            border = BorderStroke(1.dp, bannerBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .graphicsLayer {
                                    translationX = animBannerX
                                    translationY = animBannerY
                                }
                                .pointerInput(alert.id) {
                                    detectDragGestures(
                                        onDragEnd = {
                                            if (bannerDragY < -36f || kotlin.math.abs(bannerDragX) > 80f) {
                                                viewModel.dismissBannerAlert()
                                            } else {
                                                bannerDragX = 0f
                                                bannerDragY = 0f
                                            }
                                        },
                                        onDragCancel = {
                                            bannerDragX = 0f
                                            bannerDragY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            bannerDragX += dragAmount.x
                                            bannerDragY = (bannerDragY + dragAmount.y).coerceAtMost(20f)
                                        }
                                    )
                                }
                                .clickable {
                                    viewModel.dismissBannerAlert()
                                    viewModel.openNotificationDeepLink(alert)
                                },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isSecretSuggestion) Icons.Filled.Lock else Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = bannerText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = cleanAlertTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = bannerText
                                        )
                                        Text(
                                            text = cleanAlertBody,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = bannerText.copy(alpha = 0.9f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.dismissBannerAlert() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "إغلاق",
                                        tint = bannerText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Sleek artistic Teacher Study Plan progress ribbon (navigates to Smart Curriculum Plan on tap)
                if (currentUser?.role == UserRole.TEACHER && currentUser?.isBusDriverAccount != true && activeSection != AppSection.SMART_CURRICULUM_PLAN) {
                    TeacherCurriculumProgressRibbon(
                        viewModel = viewModel,
                        onOpenCurriculumPlan = { viewModel.navigateToSection(AppSection.SMART_CURRICULUM_PLAN) }
                    )
                }

                // Active Section Screen Content with smooth Lottie-style fade + vertical slide transition
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = activeSection,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) +
                                slideInVertically(animationSpec = tween(240), initialOffsetY = { it / 18 }))
                                .togetherWith(fadeOut(animationSpec = tween(150)))
                        },
                        label = "active_section_transition"
                    ) { sectionState ->
                        val devLockedKey = com.example.data.DeveloperPortalBridge.serviceKeyForSection(sectionState.name)
                        if (devLockedKey != null && com.example.ui.components.isDeveloperServiceLockedNow(devLockedKey)) {
                            com.example.ui.components.DeveloperServiceLockedScreen(serviceTitle = sectionState.arabicTitle)
                        } else when (sectionState) {
                            AppSection.DASHBOARD -> DashboardScreen(
                                viewModel = viewModel,
                                onOpenNotificationsDialog = {
                                    showNotificationsSheet = true
                                    viewModel.markAllNotificationsRead()
                                },
                                onOpenReadingOasis = {
                                    if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.readingOasisEnabled) {
                                        readingOasisStartInLeaderboard = false
                                        showReadingOasisOverlay = true
                                    }
                                },
                                onOpenMathOasis = {
                                    if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.mathOasisEnabled) {
                                        showMathOasisOverlay = true
                                    }
                                },
                                onOpenQuranOasis = {
                                    if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.quranOasisEnabled) {
                                        showQuranOasisOverlay = true
                                    }
                                },
                                onOpenEnglishOasis = {
                                    if (schoolConfig.schoolStage == com.example.model.SchoolStage.PRIMARY && schoolConfig.oasesConfig.englishOasisEnabled) {
                                        showEnglishOasisOverlay = true
                                    }
                                },
                                onOpenLeaderboard = {
                                    if (schoolConfig.oasesConfig.anyEnabled) {
                                        readingOasisStartInLeaderboard = true
                                        showReadingOasisOverlay = true
                                    }
                                },
                                onJoinLiveAudioRoom = { room ->
                                    enterLiveAudioRoomGuarded(room)
                                }
                            )
                            AppSection.LIVE_OPERATIONS_RADAR -> LiveOperationsRadarScreen(viewModel = viewModel)
                            AppSection.GATE_LIVE_MONITOR -> com.example.staffattendance.GateLiveMonitorScreen(viewModel = viewModel)
                            AppSection.STAFF_SELF_ATTENDANCE -> com.example.staffattendance.StaffSelfAttendanceScreen(viewModel = viewModel)
                            AppSection.STAFF_ATTENDANCE_ADMIN -> com.example.staffattendance.StaffAttendanceAdminScreen(viewModel = viewModel)
                            AppSection.ATTENDANCE -> DailyAttendanceScreen(viewModel = viewModel)
                            AppSection.SCHOOL_TRANSPORT -> SchoolTransportFleetScreen(viewModel = viewModel)
                            AppSection.STUDENT_PERSONAL_PROFILE -> StudentPersonalProfileScreen(viewModel = viewModel)
                            AppSection.STUDENT_COMPREHENSIVE_ARCHIVE -> StudentComprehensiveArchiveScreen(viewModel = viewModel)
                            AppSection.SCHEDULE_HOMEWORK -> ScheduleAndHomeworkScreen(viewModel = viewModel)
                            AppSection.CURRICULUM_BOOKS -> CurriculumBooksScreen(viewModel = viewModel)
                            AppSection.SMART_CURRICULUM_PLAN -> SmartCurriculumHubScreen(viewModel = viewModel)
                            AppSection.EXAMS_GRADES -> ExamsAndGradesScreen(viewModel = viewModel)
                            AppSection.EXAM_QUESTIONS_GENERATOR -> TeacherExamQuestionsGeneratorScreen(viewModel = viewModel)
                            AppSection.RESULTS_ISSUANCE -> ResultsIssuanceScreen(viewModel = viewModel)
                            AppSection.STUDENT_ACTIVITIES -> StudentActivitiesScreen(viewModel = viewModel)
                            AppSection.HONOR_ROLL -> HonorRollScreen(viewModel = viewModel)
                            AppSection.TEACHER_EVALUATION -> TeacherEvaluationScreen(viewModel = viewModel)
                            AppSection.TUITION_FEES -> TuitionFeesScreen(viewModel = viewModel)
                            AppSection.REPORTS_CHAT -> ReportsAndChatScreen(viewModel = viewModel)
                            AppSection.EVENTS_NEWS -> EventsAndNewsScreen(viewModel = viewModel)
                            AppSection.LIVE_AUDIO_BROADCAST -> com.example.livebroadcast.LiveAudioBroadcastHubScreen(
                                viewModel = viewModel,
                                onEnterRoom = { room -> enterLiveAudioRoomGuarded(room) }
                            )
                            AppSection.CLASSROOM_LIVE_VIDEO -> com.example.livebroadcast.ClassroomLiveHubScreen(viewModel = viewModel)
                            AppSection.TEACHING_STAFF -> AdminAccountsScreen(viewModel = viewModel, initialForcedTab = 0)
                            AppSection.STUDENTS_DIRECTORY -> AdminAccountsScreen(viewModel = viewModel, initialForcedTab = 1)
                            AppSection.ADMIN_ACCOUNTS -> AdminAccountsScreen(viewModel = viewModel)
                            AppSection.SETTINGS -> SettingsScreen(viewModel = viewModel)
                        }
                    }

                    // Classroom Live: Global Observer + Interactive Banner + Quick Staff FAB + First-Time Showcase
                    val liveCtx = androidx.compose.ui.platform.LocalContext.current
                    val liveUser by viewModel.currentUser.collectAsState()
                    val liveStudents by viewModel.students.collectAsState()
                    val liveSessions by com.example.livebroadcast.ClassroomLiveStore.sessions.collectAsState()
                    val liveSchoolId = schoolConfig.schoolId.ifBlank { "default_school" }
                    androidx.compose.runtime.LaunchedEffect(liveSchoolId) {
                        com.example.livebroadcast.ClassroomLiveStore.startObservingSchool(liveSchoolId)
                    }
                    val dismissedLiveBannerIds = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateListOf<String>() }
                    var showClassroomShowcase by androidx.compose.runtime.remember(liveUser?.id) {
                        androidx.compose.runtime.mutableStateOf(
                            liveUser != null && !com.example.livebroadcast.hasSeenClassroomLiveShowcase(liveCtx, liveUser!!.id)
                        )
                    }
                    val activeStudentLive = androidx.compose.runtime.remember(liveSessions, liveUser, liveStudents, activeSection, dismissedLiveBannerIds.size) {
                        val u = liveUser
                        if (u == null || activeSection == AppSection.CLASSROOM_LIVE_VIDEO ||
                            u.role == com.example.model.UserRole.ADMIN || u.role == com.example.model.UserRole.TEACHER
                        ) null
                        else liveSessions.firstOrNull {
                            it.isLive && !dismissedLiveBannerIds.contains(it.id) &&
                                com.example.livebroadcast.ClassroomLiveStore.canUserViewSession(it, u, liveStudents)
                        }
                    }
                    com.example.livebroadcast.StudentLiveSessionBanner(
                        session = activeStudentLive,
                        onJoinClick = { viewModel.navigateToSection(AppSection.CLASSROOM_LIVE_VIDEO) },
                        onDismiss = { dismissedLiveBannerIds.add(it) },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    val isStaffLive = liveUser?.role == com.example.model.UserRole.ADMIN || liveUser?.role == com.example.model.UserRole.TEACHER
                    if (isStaffLive && activeSection != AppSection.CLASSROOM_LIVE_VIDEO) {
                        com.example.livebroadcast.StaffQuickBroadcastFab(
                            hasActiveLive = liveSessions.any { it.isLive },
                            onClick = { viewModel.navigateToSection(AppSection.CLASSROOM_LIVE_VIDEO) },
                            onAudioClick = { viewModel.navigateToSection(AppSection.LIVE_AUDIO_BROADCAST) },
                            modifier = Modifier
                                .align(androidx.compose.ui.AbsoluteAlignment.BottomLeft)
                                .padding(16.dp)
                        )
                    }
                    if (showClassroomShowcase && liveUser != null) {
                        com.example.livebroadcast.ClassroomLiveShowcaseDialog(
                            onDismiss = {
                                com.example.livebroadcast.markClassroomLiveShowcaseSeen(liveCtx, liveUser!!.id)
                                showClassroomShowcase = false
                            },
                            onExploreHub = {
                                viewModel.navigateToSection(AppSection.CLASSROOM_LIVE_VIDEO)
                            }
                        )
                    }
                }
            }
        }
        }
    }

    // Indexed Electronic Leave Requests Modal Dialog (launched from Side Drawer or Dashboard)
    if (showIndexedLeaveRequestsModal) {
        IndexedLeaveRequestsModalDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.dismissIndexedLeaveRequestsModal() }
        )
    }

    // Prominent Urgent Live Broadcast Invite Overlay Dialog (Recipient Side)
    pendingUrgentInvite?.let { (invite, targetRoom) ->
        com.example.livebroadcast.UrgentBroadcastInviteOverlayDialog(
            invite = invite,
            onJoinNow = {
                dismissedUrgentInviteIds.add(invite.id)
                pendingUrgentInvite = null
                enterLiveAudioRoomGuarded(targetRoom)
            },
            onDismiss = {
                dismissedUrgentInviteIds.add(invite.id)
                pendingUrgentInvite = null
            }
        )
    }

    // Gentle Android 13+ Notification Permission Rationale Dialog for Live Broadcasts
    if (showLiveNotifPermissionRationale) {
        com.example.livebroadcast.LiveNotificationPermissionRationaleDialog(
            onEnableNotifications = {
                showLiveNotifPermissionRationale = false
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    liveNotifPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onLater = {
                showLiveNotifPermissionRationale = false
            }
        )
    }

    // One-Time Smart Battery Optimization Exemption Guide for Reliable Background Alerts
    if (showBatteryOptGuidanceDialog) {
        com.example.livebroadcast.BatteryOptimizationGuidanceDialog(
            onOpenSettings = {
                showBatteryOptGuidanceDialog = false
                com.example.util.SystemNotificationHelper.openBatteryOptimizationSettings(context)
            },
            onDismiss = {
                showBatteryOptGuidanceDialog = false
            }
        )
    }

    // Principal's Urgent School Alert Modal Dialog (launched from Side Drawer)
    if (showUrgentAlertModal && currentUser?.role == UserRole.ADMIN && com.example.ui.components.isDeveloperServiceLockedNow("urgent_alerts")) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { viewModel.closeUrgentSchoolAlertModal() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            com.example.ui.components.DeveloperServiceLockedScreen("بث تنبيه عاجل", onBack = { viewModel.closeUrgentSchoolAlertModal() })
        }
    } else if (showUrgentAlertModal && currentUser?.role == UserRole.ADMIN) {
        UrgentSchoolAlertModalDialog(
            currentAlert = schoolConfig.urgentAlert,
            onDismiss = { viewModel.closeUrgentSchoolAlertModal() },
            onPublishOrUpdate = { msg, img -> viewModel.publishOrUpdateUrgentSchoolAlert(msg, img) },
            onStopOrDelete = { viewModel.deleteOrStopUrgentSchoolAlert() }
        )
    }

    // Principal's Weekly & Official Holidays Management Modal Dialog
    if (showHolidaysModal && currentUser?.role == UserRole.ADMIN && com.example.ui.components.isDeveloperServiceLockedNow("official_holidays")) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { viewModel.closeHolidaysManagementModal() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            com.example.ui.components.DeveloperServiceLockedScreen("إدارة العطل الرسمية", onBack = { viewModel.closeHolidaysManagementModal() })
        }
    } else if (showHolidaysModal && currentUser?.role == UserRole.ADMIN) {
        SchoolHolidaysManagementModalDialog(
            holidaysConfig = holidaysConfig,
            onToggleWeeklyDay = { day -> viewModel.toggleWeeklyHolidayDay(day) },
            onSaveOfficialHoliday = { id, dateIso, title ->
                viewModel.addOrUpdateOfficialHoliday(id, dateIso, title)
            },
            onDeleteOfficialHoliday = { id -> viewModel.deleteOfficialHoliday(id) },
            onDismiss = { viewModel.closeHolidaysManagementModal() },
            toastAlert = toastAlert,
            onDismissToast = { viewModel.dismissToastAlert() }
        )
    }

    // Full Notification History Dialog (سجل الإشعارات الفورية الكامل)
    if (showNotificationsSheet) {
        AlertDialog(
            onDismissRequest = { showNotificationsSheet = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("سجل الإشعارات الفورية الكامل")
                }
            },
            text = {
                val allDistinctNotifications = remember(notifications) {
                    notifications.distinctBy { it.id }
                }
                var notificationsVisibleCount by remember(allDistinctNotifications.size) {
                    mutableStateOf(6)
                }
                val displayedNotifications = remember(allDistinctNotifications, notificationsVisibleCount) {
                    allDistinctNotifications.take(notificationsVisibleCount)
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    items(displayedNotifications, key = { it.id }) { notif ->
                        val cleanTitle = com.example.util.InputSanitizer.stripEmojis(notif.title)
                        val cleanBody = com.example.util.InputSanitizer.stripEmojis(notif.body)
                        val isSecretSuggestion = cleanTitle.contains("صندوق المقترحات") || cleanTitle.contains("سرية")
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clickable {
                                    showNotificationsSheet = false
                                    viewModel.openNotificationDeepLink(notif)
                                }
                                .testTag("sheet_notif_item_${notif.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSecretSuggestion) {
                                        Icons.Filled.Lock
                                    } else {
                                        Icons.Filled.Notifications
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cleanTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = notif.createdAt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = cleanBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteNotification(notif.id) },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("delete_sheet_notif_${notif.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "حذف الإشعار",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (displayedNotifications.size < allDistinctNotifications.size) {
                        item {
                            ProgressiveInfiniteScrollFooter(
                                visibleCount = displayedNotifications.size,
                                totalCount = allDistinctNotifications.size,
                                step = 6,
                                itemLabel = "إشعار",
                                onLoadMore = {
                                    notificationsVisibleCount = (notificationsVisibleCount + 6).coerceAtMost(allDistinctNotifications.size)
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                VectorActionButton(
                    text = "إغلاق السجل",
                    icon = Icons.Filled.Check,
                    onClick = { showNotificationsSheet = false }
                )
            }
        )
    }

    idCardDialogStudent?.let { targetStu ->
        val stuBadges = remember(targetStu.id, allStudents) {
            viewModel.getStudentAutoBadges(targetStu.id)
        }
        val todayIsoStr: String = remember { com.example.ui.components.ArabicCalendarDateHelper.todayIsoDate() }
        val todayStatusLabel = viewModel.getStudentStatusForDate(targetStu, todayIsoStr).arabicLabel
        DigitalStudentIdDialog(
            student = targetStu,
            schoolConfig = schoolConfig,
            badges = stuBadges,
            todayAttendanceLabel = todayStatusLabel,
            todayIso = todayIsoStr,
            toastAlert = toastAlert,
            onDismissToast = { viewModel.dismissToastAlert() },
            onSavePng = {
                val res = DocumentAndIdExporter.saveStudentIdCardAsHighResPng(
                    context = context,
                    student = targetStu,
                    schoolConfig = schoolConfig,
                    badges = stuBadges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert(
                        "تم حفظ الهوية المدرسية بدقة عالية (PNG) في المعرض جاهزة للطباعة أو الكبس الحراري",
                        isSuccess = true
                    )
                } else {
                    viewModel.showToastAlert("تعذر حفظ الصورة: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onExportPdf = {
                val res = DocumentAndIdExporter.exportStudentIdCardPdf(
                    context = context,
                    student = targetStu,
                    schoolConfig = schoolConfig,
                    badges = stuBadges
                )
                if (res.isSuccess) {
                    viewModel.showToastAlert(
                        "تم تصدير وفتح نافذة طباعة الهوية المدرسية بصيغة PDF بنجاح",
                        isSuccess = true
                    )
                } else {
                    viewModel.showToastAlert("تعذر تصدير PDF: ${res.exceptionOrNull()?.message}", isSuccess = false)
                }
            },
            onDismiss = { idCardDialogStudent = null }
        )
    }

    if (showCanteenPosDialogFromDrawer && canManageCanteen && com.example.ui.components.isDeveloperServiceLockedNow("canteen_wallet")) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showCanteenPosDialogFromDrawer = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            com.example.ui.components.DeveloperServiceLockedScreen("محفظة وحانوت المدرسة", onBack = { showCanteenPosDialogFromDrawer = false })
        }
    } else if (showCanteenPosDialogFromDrawer && canManageCanteen) {
        val todayIsoStr = remember { com.example.ui.components.ArabicCalendarDateHelper.todayIsoDate() }
        val activeSchoolStudents = remember(allStudents, schoolConfig.schoolId) {
            allStudents.filter { it.schoolId.isEmpty() || it.schoolId == schoolConfig.schoolId }
        }
        SmartCanteenPosAndWalletDialog(
            students = activeSchoolStudents,
            todayIso = todayIsoStr,
            isCanteenWalletEnabled = schoolConfig.isCanteenWalletEnabled,
            isAdminRole = currentUser?.role == UserRole.ADMIN,
            onToggleSchoolCanteenWallet = { enabled ->
                viewModel.setSchoolCanteenWalletEnabled(enabled)
            },
            onToggleStudentWalletSuspended = { stuId, suspended ->
                viewModel.setStudentWalletSuspended(stuId, suspended)
            },
            toastAlert = toastAlert,
            onDismissToast = { viewModel.dismissToastAlert() },
            onTopUpWallet = { stuId, amountIqd, note, onComplete ->
                viewModel.topUpStudentWallet(stuId, amountIqd, note, onComplete)
            },
            onProcessPurchase = { stuId, amountIqd, itemSummary, onComplete ->
                viewModel.processCanteenPurchase(stuId, amountIqd, itemSummary) { ok, msg, _ ->
                    onComplete(ok, msg)
                }
            },
            onFindStudentByQr = { rawQr ->
                viewModel.findStudentByWalletOrQrCode(rawQr)
            },
            canteenAccountsSection = {
                val canteenAccountsList by viewModel.accounts.collectAsState()
                com.example.ui.screens.DedicatedCanteenAccountsSectionCard(
                    accounts = canteenAccountsList,
                    schoolConfig = schoolConfig,
                    viewModel = viewModel
                )
            },
            onDismiss = { showCanteenPosDialogFromDrawer = false }
        )
    }

    if (showStudentWalletDialogFromDrawer && com.example.ui.components.isDeveloperServiceLockedNow("canteen_wallet")) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showStudentWalletDialogFromDrawer = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            com.example.ui.components.DeveloperServiceLockedScreen("محفظتي والحانوت", onBack = { showStudentWalletDialogFromDrawer = false })
        }
    } else if (showStudentWalletDialogFromDrawer) {
        val walletTargetStudent = if (currentUser?.role == UserRole.PARENT) {
            selectedParentChild
        } else {
            loggedInStudentRecord
        }
        if (walletTargetStudent != null) {
            val todayIsoStr = remember { com.example.ui.components.ArabicCalendarDateHelper.todayIsoDate() }
            ParentStudentCanteenWalletDialog(
                student = walletTargetStudent,
                isParentRole = currentUser?.role == UserRole.PARENT,
                todayIso = todayIsoStr,
                isSchoolWalletEnabled = schoolConfig.isCanteenWalletEnabled,
                toastAlert = toastAlert,
                onDismissToast = { viewModel.dismissToastAlert() },
                onUpdateDailyLimit = { newLimit, onComplete ->
                    viewModel.updateStudentDailySpendLimit(walletTargetStudent.id, newLimit)
                    onComplete(true, "تم حفظ السقف اليومي بنجاح")
                },
                onOpenStudentIdCard = {
                    idCardDialogStudent = walletTargetStudent
                },
                onDismiss = { showStudentWalletDialogFromDrawer = false }
            )
        } else {
            LaunchedEffect(Unit) {
                showStudentWalletDialogFromDrawer = false
                viewModel.showToastAlert("يرجى اختيار أو ربط ملف الطالب لعرض محفظة الحانوت", isSuccess = false)
            }
        }
    }
}

@Composable
private fun LuxuryDrawerGroupCard(
    groupTitle: String,
    isDarkMode: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = groupTitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B),
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
        content()
    }
}

@Composable
private fun LuxuryDrawerMenuItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    subtitle: String? = null,
    isDarkMode: Boolean = false,
    statusDotColor: Color? = null,
    customIconContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val activeBg = if (isDarkMode) Color(0xFF065F46).copy(alpha = 0.35f) else Color(0xFFECFDF5)
    val activeTextColor = if (isDarkMode) Color(0xFFA7F3D0) else Color(0xFF065F46)
    val inactiveTextColor = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    val subtitleColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val activeIconColor = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)
    val inactiveIconColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeBg else Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    if (isDarkMode) Color(0xFF059669).copy(alpha = 0.25f) else Color(0xFFD1FAE5)
                } else {
                    if (isDarkMode) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                },
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (customIconContent != null) {
                        customIconContent()
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (selected) activeIconColor else inactiveIconColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected) activeTextColor else inactiveTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
            } else if (selected) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF059669))
                )
            }
        }
    }
}


