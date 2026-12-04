package com.example.livebroadcast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolConfig
import com.example.model.UserRole
import com.example.ui.components.DailyStatusBadgeSpec
import com.example.ui.components.SmartWelcomeProfileAvatar
import com.example.ui.components.resolveSmartAvatarPersona
import com.example.ui.theme.ArabicFontLoader

/**
 * Live WebRTC Audio Engine connection status for the Studio Top Bar & Stage.
 */
enum class AudioEngineConnectionState {
    CONNECTING,
    CONNECTED,
    ERROR
}

// =========================================================================================
// 1. UNIFIED DAY / NIGHT CLEAN SINGLE-ROW TOP BAR (Google Meet / Zoom Educational Style)
// =========================================================================================

@Composable
internal fun EducationalStudioTopBar(
    room: LiveAudioRoom,
    isPrincipalOrCreator: Boolean,
    pendingHandRaiseCount: Int,
    connectionState: AudioEngineConnectionState,
    masterPhaseState: State<Float>,
    onRequestBack: () -> Unit,
    onShareBroadcast: () -> Unit,
    onOpenStudioManageSheet: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tajawal = ArabicFontLoader.cachedFontFamily
    val liveCount = room.activeParticipants.size.coerceAtLeast(1)

    val barBg = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    val borderCol = if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder
    val btnBg = if (isDark) EduBroadcastNightSurfaceMuted else EduBroadcastDaySurfaceMuted
    val textPrimary = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary
    val textSecondary = if (isDark) EduBroadcastNightTextSecondary else EduBroadcastDayTextSecondary
    val accentEmerald = if (isDark) Color(0xFF34D399) else EduBroadcastPrimary

    val connectionLabel = when (connectionState) {
        AudioEngineConnectionState.CONNECTED -> "متصل"
        AudioEngineConnectionState.CONNECTING -> "جارٍ الاتصال..."
        AudioEngineConnectionState.ERROR -> "انقطع الاتصال"
    }

    Surface(
        color = barBg,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("educational_studio_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Right (RTL Start): Clean Back Button
                Surface(
                    onClick = onRequestBack,
                    shape = CircleShape,
                    color = btnBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier
                        .size(44.dp)
                        .semantics { contentDescription = "العودة" }
                        .testTag("studio_top_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioBackArrowCanvasIcon(
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Center: Session Title + Calm Live & Connection Status Line
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = room.title,
                        fontFamily = tajawal,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PulsingLiveDotCanvas(
                            size = 8.dp,
                            dotColor = EduBroadcastDangerRed,
                            ringColor = EduBroadcastDangerRed.copy(alpha = 0.45f),
                            phaseState = masterPhaseState
                        )
                        Text(
                            text = "مباشر",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFFCA5A5) else EduBroadcastDangerRed,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "•",
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            color = textSecondary.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "$liveCount حاضر",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "•",
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            color = textSecondary.copy(alpha = 0.6f)
                        )
                        StudioConnectionStatusDotCanvas(
                            connectionState = connectionState,
                            masterPhaseState = masterPhaseState,
                            modifier = Modifier.size(8.dp)
                        )
                        Text(
                            text = connectionLabel,
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Left (RTL End): Clean Share Invitation Button (Canvas icon)
                Surface(
                    onClick = onShareBroadcast,
                    shape = CircleShape,
                    color = btnBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier
                        .size(42.dp)
                        .semantics { contentDescription = "مشاركة دعوة البث" }
                        .testTag("studio_top_share_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioShareCanvasIcon(
                            tint = accentEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Host / Principal Only: Tidy Capsule "الإدارة" Button
                if (isPrincipalOrCreator) {
                    Surface(
                        onClick = onOpenStudioManageSheet,
                        shape = RoundedCornerShape(50),
                        color = if (isDark) EduBroadcastPrimarySoftNight else EduBroadcastPrimarySoftDay,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (pendingHandRaiseCount > 0) EduBroadcastAmber else accentEmerald.copy(alpha = 0.40f)
                        ),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("studio_top_manage_pill_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioShieldCanvasIcon(
                                tint = accentEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "الإدارة",
                                fontFamily = tajawal,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (pendingHandRaiseCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .background(EduBroadcastDangerRed),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pendingHandRaiseCount.coerceAtMost(99).toString(),
                                        fontFamily = tajawal,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = borderCol)
        }
    }
}

// =========================================================================================
// 2. UNIFIED DAY / NIGHT STUDIO MANAGEMENT ACTION SHEET ("الإدارة")
// =========================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudioManagementActionSheet(
    pendingHandRaiseCount: Int,
    activeParticipantsCount: Int,
    onOpenModeration: () -> Unit,
    onOpenUrgentInvite: () -> Unit,
    onOpenCoHostManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tajawal = ArabicFontLoader.cachedFontFamily

    val sheetBg = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    val cardBg = if (isDark) EduBroadcastNightSurfaceMuted else EduBroadcastDayBg
    val borderCol = if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder
    val textPrimary = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary
    val textSecondary = if (isDark) EduBroadcastNightTextSecondary else EduBroadcastDayTextSecondary
    val accentEmerald = if (isDark) Color(0xFF34D399) else EduBroadcastPrimary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = sheetBg,
        contentColor = textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("studio_management_action_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentEmerald.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StudioShieldCanvasIcon(
                            tint = accentEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "إدارة البث المباشر",
                            fontFamily = tajawal,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textPrimary
                        )
                        Text(
                            text = "تحكّم كامل بالمشاركين والمتحدثين والدعوات",
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                }

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioCloseCanvasIcon(
                            tint = textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            ManagementActionRowCard(
                title = "المشاركون والرقابة",
                subtitle = if (pendingHandRaiseCount > 0) {
                    "$pendingHandRaiseCount طلب مداخلة بانتظار موافقتك • $activeParticipantsCount حاضر"
                } else {
                    "إدارة الحضور، طلبات المداخلة، الكتم، والطرد أو الحظر"
                },
                accentColor = accentEmerald,
                cardBg = cardBg,
                borderCol = borderCol,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                badgeCount = pendingHandRaiseCount,
                testTagName = "manage_sheet_moderation_btn",
                onClick = {
                    onDismiss()
                    onOpenModeration()
                },
                icon = {
                    StudioGroupCanvasIcon(
                        tint = accentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            ManagementActionRowCard(
                title = "تنبيه عضو للدخول",
                subtitle = "إرسال تنبيه عاجل لعضو أو أكثر للانضمام فوراً إلى القاعة",
                accentColor = EduBroadcastAmber,
                cardBg = cardBg,
                borderCol = borderCol,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                badgeCount = 0,
                testTagName = "manage_sheet_urgent_invite_btn",
                onClick = {
                    onDismiss()
                    onOpenUrgentInvite()
                },
                icon = {
                    StudioBellCanvasIcon(
                        tint = EduBroadcastAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            ManagementActionRowCard(
                title = "تخصيص المتحدثين",
                subtitle = "تخويل أو سحب صلاحية التحدث من الكادر التدريسي",
                accentColor = EduBroadcastPrimaryLight,
                cardBg = cardBg,
                borderCol = borderCol,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                badgeCount = 0,
                testTagName = "manage_sheet_cohosts_btn",
                onClick = {
                    onDismiss()
                    onOpenCoHostManager()
                },
                icon = {
                    StudioAddSpeakerCanvasIcon(
                        tint = accentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ManagementActionRowCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    cardBg: Color,
    borderCol: Color,
    textPrimary: Color,
    textSecondary: Color,
    badgeCount: Int,
    testTagName: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = tajawal,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary
                )
                Text(
                    text = subtitle,
                    fontFamily = tajawal,
                    fontSize = 11.5.sp,
                    color = textSecondary,
                    lineHeight = 17.sp
                )
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(EduBroadcastDangerRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(99).toString(),
                        fontFamily = tajawal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// =========================================================================================
// 3. ORGANIZED DAY / NIGHT SPEAKERS STAGE + INSTANT HAND-RAISE STRIP + AUDIENCE GRID
// =========================================================================================

@Composable
internal fun EducationalStudioStageBody(
    room: LiveAudioRoom,
    currentUserId: String,
    schoolConfig: SchoolConfig,
    isPrincipalOrCreator: Boolean,
    isMutedByAdmin: Boolean,
    canSpeakNow: Boolean,
    hasAudioPermission: Boolean,
    permissionDeniedOnce: Boolean,
    isLocalMicOn: Boolean,
    connectionState: AudioEngineConnectionState,
    connectionErrorText: String?,
    showPromotionBanner: Boolean,
    masterPhaseState: State<Float>,
    contentPadding: PaddingValues,
    onDismissPromotionBanner: () -> Unit,
    onRetryConnection: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onGrantSpeak: (LiveRoomParticipant) -> Unit,
    onDeclineSpeakRequest: (LiveRoomParticipant) -> Unit,
    onOpenModerationForParticipant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tajawal = ArabicFontLoader.cachedFontFamily

    val cardBg = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    val borderCol = if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder
    val mutedSurface = if (isDark) EduBroadcastNightSurfaceMuted else EduBroadcastDaySurfaceMuted
    val textPrimary = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary
    val textSecondary = if (isDark) EduBroadcastNightTextSecondary else EduBroadcastDayTextSecondary
    val accentEmerald = if (isDark) Color(0xFF34D399) else EduBroadcastPrimary

    val participantsList = remember(room.activeParticipants) {
        room.activeParticipants.values.toList()
    }

    val hostParticipant = remember(participantsList, room.hostId, room.hostName, room.hostAvatarUrl, room.hostRole, room.hostGender) {
        participantsList.firstOrNull { it.userId == room.hostId } ?: LiveRoomParticipant(
            userId = room.hostId,
            fullName = room.hostName,
            role = room.hostRole,
            avatarUrl = room.hostAvatarUrl,
            gender = room.hostGender,
            joinedAt = room.createdAt,
            isMicOn = true,
            isSpeaking = false
        )
    }

    val promotedSpeakers = remember(participantsList, room.hostId, room.coHosts, room.mutedUserIds) {
        participantsList.filter { p ->
            p.userId != room.hostId &&
                !room.isUserMuted(p.userId) &&
                room.canParticipantSpeak(p.userId, p.role)
        }.sortedBy { it.fullName }
    }

    val handRaisers = remember(participantsList, room.handRaisedUserIds, room.hostId, room.coHosts, room.mutedUserIds) {
        participantsList.filter { p ->
            p.userId != room.hostId &&
                room.hasRaisedHand(p.userId) &&
                !room.canParticipantSpeak(p.userId, p.role) &&
                !room.isUserMuted(p.userId)
        }.sortedBy { it.joinedAt }
    }

    val listeners = remember(participantsList, room.hostId, room.coHosts, room.mutedUserIds, room.handRaisedUserIds) {
        participantsList.filter { p ->
            p.userId != room.hostId &&
                (room.isUserMuted(p.userId) || !room.canParticipantSpeak(p.userId, p.role))
        }.sortedWith(
            compareByDescending<LiveRoomParticipant> { room.hasRaisedHand(it.userId) }
                .thenBy { it.fullName }
        )
    }

    val isSelfHost = hostParticipant.userId == currentUserId
    val hostMicOn = if (isSelfHost) (canSpeakNow && hasAudioPermission && isLocalMicOn) else hostParticipant.isMicOn

    val hostRoleEnum = remember(hostParticipant.role) {
        runCatching { UserRole.valueOf(hostParticipant.role) }.getOrDefault(UserRole.ADMIN)
    }
    val hostRoleCapsuleTitle = remember(hostRoleEnum) {
        when (hostRoleEnum) {
            UserRole.TEACHER -> "المعلّم"
            else -> "مشرف البث"
        }
    }
    val hostPersona = remember(hostParticipant.userId, hostParticipant.gender, hostParticipant.fullName, hostRoleEnum, schoolConfig.schoolGenderType) {
        resolveSmartAvatarPersona(
            role = hostRoleEnum,
            gender = hostParticipant.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = hostParticipant.fullName
        )
    }
    val hostAvatarBadge = remember(isDark) {
        DailyStatusBadgeSpec(
            label = "مشرف",
            ringColors = listOf(EduBroadcastPrimary, EduBroadcastPrimaryLight),
            pillBackground = EduBroadcastPrimary,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Optional Banner 1: Connection Error
        if (connectionState == AudioEngineConnectionState.ERROR) {
            item(key = "banner_connection_error") {
                CalmRoomStatusBanner(
                    isDark = isDark,
                    accentColor = EduBroadcastDangerRed,
                    softBg = if (isDark) EduBroadcastDangerSoftNight else EduBroadcastDangerSoftDay,
                    title = connectionErrorText ?: "تعذّر الاتصال بخادم الصوت حالياً",
                    actionLabel = "إعادة الاتصال",
                    onAction = onRetryConnection,
                    testTagName = "studio_retry_connection_btn"
                )
            }
        }

        // Optional Banner 2: Admin-Muted Notice
        if (isMutedByAdmin) {
            item(key = "banner_admin_muted") {
                CalmRoomStatusBanner(
                    isDark = isDark,
                    accentColor = EduBroadcastDangerRed,
                    softBg = if (isDark) EduBroadcastDangerSoftNight else EduBroadcastDangerSoftDay,
                    title = "تم كتم صوتك من قِبل الإدارة — يمكنك الاستماع للبث فقط",
                    actionLabel = null,
                    onAction = {},
                    testTagName = "studio_admin_muted_banner"
                )
            }
        }

        // Optional Banner 3: Promoted Speaker Welcome
        if (showPromotionBanner && canSpeakNow && !isPrincipalOrCreator) {
            item(key = "banner_promoted_welcome") {
                CalmRoomStatusBanner(
                    isDark = isDark,
                    accentColor = EduBroadcastPrimary,
                    softBg = if (isDark) EduBroadcastPrimarySoftNight else EduBroadcastPrimarySoftDay,
                    title = "أنت الآن متحدث على المنصة — يمكنك استخدام الميكروفون",
                    actionLabel = "حسناً",
                    onAction = onDismissPromotionBanner,
                    testTagName = "studio_promoted_welcome_banner"
                )
            }
        }

        // Optional Banner 4: Missing Mic Permission (Authorized Speakers ONLY)
        if (canSpeakNow && !hasAudioPermission) {
            item(key = "banner_mic_permission") {
                CalmRoomStatusBanner(
                    isDark = isDark,
                    accentColor = EduBroadcastAmber,
                    softBg = if (isDark) EduBroadcastAmberSoftNight else EduBroadcastAmberSoftDay,
                    title = if (permissionDeniedOnce) {
                        "يلزم تفعيل إذن الميكروفون من إعدادات التطبيق للتحدث"
                    } else {
                        "امنح إذن الميكروفون ليصل صوتك بوضوح للجميع"
                    },
                    actionLabel = if (permissionDeniedOnce) "الإعدادات" else "تفعيل",
                    onAction = if (permissionDeniedOnce) onOpenAppSettings else onRequestMicPermission,
                    testTagName = "studio_grant_mic_permission_btn"
                )
            }
        }

        // 1) SPEAKERS STAGE CARD (Host at Lead — NO CROWN! — + Promoted Students/Staff smoothly below)
        item(key = "educational_speakers_stage_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = if (isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("educational_speakers_stage_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Stage header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            StudioMicCanvasIcon(
                                isMicOn = true,
                                tint = accentEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "منصة المتحدثين",
                                fontFamily = tajawal,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mutedSurface,
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Text(
                                text = "${1 + promotedSpeakers.size} على المنصة",
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Lead Host Avatar (Clean circular frame + subtle Meet-style emerald ripple, ZERO crown!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(118.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            SpeakerSubtleRippleRingCanvas(
                                isActive = hostMicOn,
                                isHost = true,
                                isDark = isDark,
                                masterPhaseState = masterPhaseState,
                                modifier = Modifier.fillMaxSize()
                            )

                            SmartWelcomeProfileAvatar(
                                photoSource = hostParticipant.avatarUrl,
                                contentDescription = hostParticipant.fullName,
                                persona = hostPersona,
                                statusBadge = hostAvatarBadge,
                                onClick = { if (isPrincipalOrCreator) onOpenModerationForParticipant() },
                                avatarSize = 88.dp,
                                showStatusBadge = false
                            )
                        }

                        // Host Name + Subtle Google Meet Speaking Bars right beside name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = if (isSelfHost) "${hostParticipant.fullName} (أنت)" else hostParticipant.fullName,
                                fontFamily = tajawal,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            MeetStyleSpeakingBarsCanvas(
                                isActive = hostMicOn,
                                barColor = accentEmerald,
                                masterPhaseState = masterPhaseState,
                                modifier = Modifier.size(width = 18.dp, height = 14.dp)
                            )
                        }

                        // Clean capsule badge ("مشرف البث" / "المعلّم") + tiny mic status indicator
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hostMicOn) {
                                if (isDark) EduBroadcastPrimarySoftNight else EduBroadcastPrimarySoftDay
                            } else {
                                mutedSurface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (hostMicOn) accentEmerald.copy(alpha = 0.42f) else borderCol
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioMicCanvasIcon(
                                    isMicOn = hostMicOn,
                                    tint = if (hostMicOn) accentEmerald else EduBroadcastDangerRed,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$hostRoleCapsuleTitle • ${if (hostMicOn) "يتحدث الآن" else "مكتوم"}",
                                    fontFamily = tajawal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hostMicOn) {
                                        if (isDark) Color(0xFFA7F3D0) else EduBroadcastPrimary
                                    } else {
                                        textSecondary
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Promoted Student / Staff Speakers (Smooth spring appearance below Host)
                    AnimatedVisibility(
                        visible = promotedSpeakers.isNotEmpty(),
                        enter = fadeIn() + expandVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(thickness = 1.dp, color = borderCol)

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val columns = if (maxWidth >= 380.dp) 3 else 2
                                val rows = remember(promotedSpeakers, columns) {
                                    promotedSpeakers.chunked(columns)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    rows.forEach { rowSpeakers ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowSpeakers.forEach { speaker ->
                                                val isSelf = speaker.userId == currentUserId
                                                val micOn = if (isSelf) {
                                                    canSpeakNow && hasAudioPermission && isLocalMicOn
                                                } else {
                                                    speaker.isMicOn
                                                }
                                                PromotedSpeakerStageTile(
                                                    speaker = speaker,
                                                    isSelf = isSelf,
                                                    isMicOn = micOn,
                                                    isDark = isDark,
                                                    schoolConfig = schoolConfig,
                                                    masterPhaseState = masterPhaseState,
                                                    onClick = { if (isPrincipalOrCreator) onOpenModerationForParticipant() },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(columns - rowSpeakers.size) {
                                                Spacer(modifier = Modifier.weight(1f))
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

        // 2) HOST-ONLY INSTANT HAND-RAISE APPROVAL BANNER (Above Audience Card)
        if (isPrincipalOrCreator && handRaisers.isNotEmpty()) {
            item(key = "host_hand_raise_queue") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) EduBroadcastAmberSoftNight else EduBroadcastAmberSoftDay,
                    border = BorderStroke(1.dp, EduBroadcastAmber.copy(alpha = if (isDark) 0.45f else 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("host_hand_raise_queue_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            WavingHandBadgeCanvasIcon(
                                tint = EduBroadcastAmber,
                                isWaving = true,
                                masterPhaseState = masterPhaseState,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "طلبات المداخلة (${handRaisers.size})",
                                fontFamily = tajawal,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
                            )
                        }

                        handRaisers.forEach { requester ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${requester.fullName} يطلب المداخلة",
                                    fontFamily = tajawal,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Surface(
                                    onClick = { onGrantSpeak(requester) },
                                    shape = RoundedCornerShape(50),
                                    color = EduBroadcastPrimary,
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("stage_approve_hand_${requester.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StudioCheckCanvasIcon(tint = Color.White, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "سماح",
                                            fontFamily = tajawal,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onDeclineSpeakRequest(requester) },
                                    shape = RoundedCornerShape(50),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, borderCol),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("stage_decline_hand_${requester.userId}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "تجاهل",
                                            fontFamily = tajawal,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textSecondary,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3) CLEAN AUDIENCE GRID CARD ("المستمعون في القاعة")
        item(key = "clean_audience_grid_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = if (isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clean_audience_grid_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            StudioGroupCanvasIcon(
                                tint = accentEmerald,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "المستمعون في القاعة (${listeners.size})",
                                fontFamily = tajawal,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mutedSurface,
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Text(
                                text = room.audienceDisplayLabel,
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (listeners.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "بانتظار انضمام المستمعين إلى القاعة...",
                                fontFamily = tajawal,
                                fontSize = 12.5.sp,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columns = if (maxWidth >= 420.dp) 4 else 3
                            val listenerRows = remember(listeners, columns) {
                                listeners.chunked(columns)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                listenerRows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { listener ->
                                            AudienceMemberCleanTile(
                                                participant = listener,
                                                isSelf = listener.userId == currentUserId,
                                                hasRaisedHand = room.hasRaisedHand(listener.userId),
                                                isMuted = room.isUserMuted(listener.userId),
                                                isDark = isDark,
                                                schoolConfig = schoolConfig,
                                                masterPhaseState = masterPhaseState,
                                                onClick = { if (isPrincipalOrCreator) onOpenModerationForParticipant() },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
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
}

@Composable
private fun CalmRoomStatusBanner(
    isDark: Boolean,
    accentColor: Color,
    softBg: Color,
    title: String,
    actionLabel: String?,
    onAction: () -> Unit,
    testTagName: String
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val textColor = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = softBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.45f else 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                fontFamily = tajawal,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
            if (!actionLabel.isNullOrBlank()) {
                Surface(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    color = accentColor,
                    modifier = Modifier.height(32.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = actionLabel,
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotedSpeakerStageTile(
    speaker: LiveRoomParticipant,
    isSelf: Boolean,
    isMicOn: Boolean,
    isDark: Boolean,
    schoolConfig: SchoolConfig,
    masterPhaseState: State<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val textPrimary = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary
    val textSecondary = if (isDark) EduBroadcastNightTextSecondary else EduBroadcastDayTextSecondary
    val accentEmerald = if (isDark) Color(0xFF34D399) else EduBroadcastPrimary
    val mutedSurface = if (isDark) EduBroadcastNightSurfaceMuted else EduBroadcastDaySurfaceMuted

    val roleEnum = remember(speaker.role) {
        runCatching { UserRole.valueOf(speaker.role) }.getOrDefault(UserRole.STUDENT)
    }
    val persona = remember(speaker.userId, speaker.gender, speaker.fullName, roleEnum, schoolConfig.schoolGenderType) {
        resolveSmartAvatarPersona(
            role = roleEnum,
            gender = speaker.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = speaker.fullName
        )
    }
    val badge = remember {
        DailyStatusBadgeSpec(
            label = "متحدث",
            ringColors = listOf(EduBroadcastPrimary, EduBroadcastPrimaryLight),
            pillBackground = EduBroadcastPrimary,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier.size(78.dp),
            contentAlignment = Alignment.Center
        ) {
            SpeakerSubtleRippleRingCanvas(
                isActive = isMicOn,
                isHost = false,
                isDark = isDark,
                masterPhaseState = masterPhaseState,
                modifier = Modifier.fillMaxSize()
            )
            SmartWelcomeProfileAvatar(
                photoSource = speaker.avatarUrl,
                contentDescription = speaker.fullName,
                persona = persona,
                statusBadge = badge,
                onClick = onClick,
                avatarSize = 58.dp,
                showStatusBadge = false
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isSelf) "أنت" else speaker.fullName.substringBefore(" "),
                fontFamily = tajawal,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MeetStyleSpeakingBarsCanvas(
                isActive = isMicOn,
                barColor = accentEmerald,
                masterPhaseState = masterPhaseState,
                modifier = Modifier.size(width = 14.dp, height = 11.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = if (isMicOn) {
                if (isDark) EduBroadcastPrimarySoftNight else EduBroadcastPrimarySoftDay
            } else {
                mutedSurface
            }
        ) {
            Text(
                text = if (isMicOn) "يتحدث الآن" else "مكتوم",
                fontFamily = tajawal,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isMicOn) {
                    if (isDark) Color(0xFFA7F3D0) else EduBroadcastPrimary
                } else {
                    textSecondary
                },
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AudienceMemberCleanTile(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    hasRaisedHand: Boolean,
    isMuted: Boolean,
    isDark: Boolean,
    schoolConfig: SchoolConfig,
    masterPhaseState: State<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val textPrimary = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary
    val textSecondary = if (isDark) EduBroadcastNightTextSecondary else EduBroadcastDayTextSecondary
    val cardBg = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    val roleEnum = remember(participant.role) {
        runCatching { UserRole.valueOf(participant.role) }.getOrDefault(UserRole.STUDENT)
    }
    val persona = remember(participant.userId, participant.gender, participant.fullName, roleEnum, schoolConfig.schoolGenderType) {
        resolveSmartAvatarPersona(
            role = roleEnum,
            gender = participant.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = participant.fullName
        )
    }
    val badge = remember(hasRaisedHand, isMuted, isDark) {
        DailyStatusBadgeSpec(
            label = roleEnum.arabicTitle,
            ringColors = when {
                hasRaisedHand -> listOf(EduBroadcastAmber, Color(0xFFF59E0B))
                isMuted -> listOf(EduBroadcastDangerRed, Color(0xFFF87171))
                isDark -> listOf(EduBroadcastNightBorder, Color(0xFF36524A))
                else -> listOf(Color(0xFFC8DBD3), Color(0xFFE2ECE7))
            },
            pillBackground = EduBroadcastPrimary,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center
        ) {
            SmartWelcomeProfileAvatar(
                photoSource = participant.avatarUrl,
                contentDescription = participant.fullName,
                persona = persona,
                statusBadge = badge,
                onClick = onClick,
                avatarSize = 52.dp,
                showStatusBadge = false
            )

            if (hasRaisedHand) {
                Surface(
                    shape = CircleShape,
                    color = EduBroadcastAmber,
                    border = BorderStroke(1.5.dp, cardBg),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        WavingHandBadgeCanvasIcon(
                            tint = Color.White,
                            isWaving = true,
                            masterPhaseState = masterPhaseState,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else if (isMuted) {
                Surface(
                    shape = CircleShape,
                    color = EduBroadcastDangerRed,
                    border = BorderStroke(1.5.dp, cardBg),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioMicCanvasIcon(
                            isMicOn = false,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = if (isSelf) "أنت" else participant.fullName,
            fontFamily = tajawal,
            fontSize = 11.5.sp,
            fontWeight = if (hasRaisedHand) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (hasRaisedHand) EduBroadcastAmber else textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        if (hasRaisedHand) {
            Text(
                text = "يرفع يده",
                fontFamily = tajawal,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = EduBroadcastAmber,
                maxLines = 1,
                softWrap = false
            )
        } else if (isMuted) {
            Text(
                text = "مكتوم",
                fontFamily = tajawal,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// =========================================================================================
// 4. CLEAN MODERN MATTE BOTTOM DOCK (Google Meet / Zoom / Apple Style — ZERO SILENT REACTIONS!)
// =========================================================================================

@Composable
internal fun CleanModernStudioDock(
    canSpeakNow: Boolean,
    isPrincipalOrCreator: Boolean,
    isMutedByAdmin: Boolean,
    hasAudioPermission: Boolean,
    isLocalMicOn: Boolean,
    hasSelfRaisedHand: Boolean,
    pendingHandRaiseCount: Int,
    activeAudioRoute: BroadcastAudioRoute,
    masterPhaseState: State<Float>,
    onToggleMic: () -> Unit,
    onCycleAudioRoute: () -> Unit,
    onToggleRaiseHand: () -> Unit,
    onOpenModeration: () -> Unit,
    onRequestEndOrLeave: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val dockBg = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    val borderCol = if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder
    val neutralBtnBg = if (isDark) EduBroadcastNightSurfaceMuted else EduBroadcastDaySurfaceMuted
    val neutralIconTint = if (isDark) EduBroadcastNightTextPrimary else EduBroadcastDayTextPrimary
    val labelColor = if (isDark) EduBroadcastNightTextSecondary else EduBroadcastDayTextSecondary

    val routeShortWord = when (activeAudioRoute) {
        BroadcastAudioRoute.SPEAKER -> "مكبّر"
        BroadcastAudioRoute.EARPIECE -> "سماعة"
        BroadcastAudioRoute.BLUETOOTH -> "بلوتوث"
    }

    Surface(
        color = dockBg,
        shadowElevation = if (isDark) 0.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clean_modern_studio_dock")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = borderCol)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                // 1) Microphone Button (Authorized Speakers / Host ONLY — Listeners have ZERO mic button!)
                if (canSpeakNow) {
                    val micActive = hasAudioPermission && isLocalMicOn
                    val micBg = when {
                        !hasAudioPermission -> if (isDark) EduBroadcastAmberSoftNight else EduBroadcastAmberSoftDay
                        micActive -> EduBroadcastPrimary
                        else -> if (isDark) EduBroadcastDangerSoftNight else EduBroadcastDangerSoftDay
                    }
                    val micTint = when {
                        !hasAudioPermission -> EduBroadcastAmber
                        micActive -> Color.White
                        else -> EduBroadcastDangerRed
                    }
                    val micBorder = when {
                        !hasAudioPermission -> EduBroadcastAmber.copy(alpha = 0.45f)
                        micActive -> EduBroadcastPrimary
                        else -> EduBroadcastDangerRed.copy(alpha = 0.35f)
                    }
                    val micLabel = when {
                        !hasAudioPermission -> "تفعيل"
                        micActive -> "الميكروفون"
                        else -> "مكتوم"
                    }

                    MatteDockActionItem(
                        label = micLabel,
                        labelColor = if (micActive) (if (isDark) Color(0xFFA7F3D0) else EduBroadcastPrimary) else labelColor,
                        containerColor = micBg,
                        borderColor = micBorder,
                        contentDescriptionText = micLabel,
                        testTagName = "studio_mic_toggle_btn",
                        onClick = onToggleMic
                    ) {
                        StudioMatteMicCanvasIcon(
                            isMicOn = micActive,
                            tint = micTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 2) Audio Output Route Button (Speaker / Earpiece / Bluetooth)
                MatteDockActionItem(
                    label = routeShortWord,
                    labelColor = labelColor,
                    containerColor = neutralBtnBg,
                    borderColor = borderCol,
                    contentDescriptionText = "تبديل مخرج الصوت: ${activeAudioRoute.arabicLabel}",
                    testTagName = "studio_audio_route_btn",
                    onClick = onCycleAudioRoute
                ) {
                    StudioMatteAudioRouteCanvasIcon(
                        route = activeAudioRoute,
                        tint = neutralIconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 3) Host Moderation OR Listener Raise Hand
                if (isPrincipalOrCreator) {
                    val modBg = if (pendingHandRaiseCount > 0) {
                        if (isDark) EduBroadcastAmberSoftNight else EduBroadcastAmberSoftDay
                    } else {
                        neutralBtnBg
                    }
                    val modBorder = if (pendingHandRaiseCount > 0) {
                        EduBroadcastAmber.copy(alpha = 0.55f)
                    } else {
                        borderCol
                    }
                    val modTint = if (pendingHandRaiseCount > 0) EduBroadcastAmber else neutralIconTint

                    MatteDockActionItem(
                        label = "الرقابة",
                        labelColor = if (pendingHandRaiseCount > 0) EduBroadcastAmber else labelColor,
                        containerColor = modBg,
                        borderColor = modBorder,
                        contentDescriptionText = "إدارة المشاركين والرقابة",
                        badgeCount = pendingHandRaiseCount,
                        testTagName = "studio_moderation_orb_btn",
                        onClick = onOpenModeration
                    ) {
                        StudioShieldCanvasIcon(
                            tint = modTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else if (!canSpeakNow) {
                    val handEnabled = !isMutedByAdmin
                    val handBg = when {
                        isMutedByAdmin -> neutralBtnBg
                        hasSelfRaisedHand -> EduBroadcastAmber
                        else -> neutralBtnBg
                    }
                    val handBorder = when {
                        isMutedByAdmin -> borderCol
                        hasSelfRaisedHand -> EduBroadcastAmber
                        else -> borderCol
                    }
                    val handTint = when {
                        isMutedByAdmin -> labelColor.copy(alpha = 0.5f)
                        hasSelfRaisedHand -> Color.White
                        else -> neutralIconTint
                    }
                    val handLabel = when {
                        isMutedByAdmin -> "مكتوم"
                        hasSelfRaisedHand -> "بانتظار"
                        else -> "رفع اليد"
                    }

                    MatteDockActionItem(
                        label = handLabel,
                        labelColor = if (hasSelfRaisedHand) EduBroadcastAmber else labelColor,
                        containerColor = handBg,
                        borderColor = handBorder,
                        contentDescriptionText = if (hasSelfRaisedHand) "إلغاء رفع اليد" else "رفع اليد للمداخلة",
                        enabled = handEnabled,
                        testTagName = "studio_raise_hand_btn",
                        onClick = onToggleRaiseHand
                    ) {
                        WavingHandBadgeCanvasIcon(
                            tint = handTint,
                            isWaving = hasSelfRaisedHand,
                            masterPhaseState = masterPhaseState,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 4) End Broadcast (Host) / Leave Room (Participant)
                val endLabel = if (isPrincipalOrCreator) "إنهاء" else "مغادرة"
                MatteDockActionItem(
                    label = endLabel,
                    labelColor = if (isDark) Color(0xFFFCA5A5) else EduBroadcastDangerRed,
                    containerColor = EduBroadcastDangerRed,
                    borderColor = EduBroadcastDangerRed,
                    contentDescriptionText = if (isPrincipalOrCreator) "إنهاء البث للجميع" else "مغادرة البث",
                    testTagName = "studio_end_or_leave_btn",
                    onClick = onRequestEndOrLeave
                ) {
                    StudioMatteEndOrLeaveCanvasIcon(
                        isEndBroadcast = isPrincipalOrCreator,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MatteDockActionItem(
    label: String,
    labelColor: Color,
    containerColor: Color,
    borderColor: Color,
    contentDescriptionText: String,
    testTagName: String,
    enabled: Boolean = true,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "matte_dock_btn_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                onClick = onClick,
                enabled = enabled,
                interactionSource = interactionSource,
                shape = CircleShape,
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = if (enabled) 1f else 0.48f
                    }
                    .semantics { contentDescription = contentDescriptionText }
                    .testTag(testTagName)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    iconContent()
                }
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(EduBroadcastDangerRed),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(99).toString(),
                        fontFamily = tajawal,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Text(
            text = label,
            fontFamily = tajawal,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            maxLines = 1,
            softWrap = false
        )
    }
}
