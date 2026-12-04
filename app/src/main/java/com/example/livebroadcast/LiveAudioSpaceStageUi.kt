package com.example.livebroadcast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
// 1. ULTRA-CLEAN SINGLE-ROW OBSIDIAN STUDIO TOP BAR (ZERO TRUNCATED BUTTONS)
// =========================================================================================

@Composable
internal fun ObsidianStudioTopBar(
    room: LiveAudioRoom,
    isPrincipalOrCreator: Boolean,
    pendingHandRaiseCount: Int,
    connectionState: AudioEngineConnectionState,
    masterPhaseState: State<Float>,
    onRequestBack: () -> Unit,
    onOpenStudioManageSheet: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val liveCount = room.activeParticipants.size.coerceAtLeast(1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("obsidian_studio_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Right (RTL Start): Circular Frosted Glass Back Button
        Surface(
            onClick = onRequestBack,
            shape = CircleShape,
            color = ObsidianGlassFill,
            border = BorderStroke(1.dp, ObsidianGlassBorder),
            modifier = Modifier
                .size(44.dp)
                .semantics { contentDescription = "العودة" }
                .testTag("studio_top_back_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                StudioBackArrowCanvasIcon(
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Center-Start: Room Title + Compact Live Subtitle
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = room.title,
                fontFamily = tajawal,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulsingLiveDotCanvas(
                    size = 8.dp,
                    phaseState = masterPhaseState
                )
                Text(
                    text = "مباشر",
                    fontFamily = tajawal,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFCA5A5),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "•",
                    fontFamily = tajawal,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.45f)
                )
                Text(
                    text = "$liveCount حاضر",
                    fontFamily = tajawal,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(2.dp))
                StudioConnectionStatusDotCanvas(
                    connectionState = connectionState,
                    masterPhaseState = masterPhaseState,
                    modifier = Modifier.size(9.dp)
                )
            }
        }

        // Left (RTL End — Host/Principal ONLY): Single Sleek Frosted Pill "الإدارة"
        if (isPrincipalOrCreator) {
            Surface(
                onClick = onOpenStudioManageSheet,
                shape = RoundedCornerShape(50),
                color = ObsidianGlassFill,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (pendingHandRaiseCount > 0) StudioGoldGlow.copy(alpha = 0.72f) else ObsidianGlassBorder
                ),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("studio_top_manage_pill_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    StudioShieldCanvasIcon(
                        tint = StudioGoldGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "الإدارة",
                        fontFamily = tajawal,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (pendingHandRaiseCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(StudioCoralMuted),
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
}

// =========================================================================================
// 2. ORGANIZED DARK-OBSIDIAN STUDIO MANAGEMENT ACTION SHEET ("الإدارة")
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tajawal = ArabicFontLoader.cachedFontFamily

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = ObsidianSheetSurface,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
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
                            .background(StudioGoldGlow.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StudioShieldCanvasIcon(
                            tint = StudioGoldGlow,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "إدارة البث المباشر",
                            fontFamily = tajawal,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "تحكّم كامل بالمشاركين والمتحدثين والدعوات",
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = ObsidianGlassFill,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioCloseCanvasIcon(
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Action 1: المشاركون والرقابة
            ManagementActionRowCard(
                title = "المشاركون والرقابة",
                subtitle = if (pendingHandRaiseCount > 0) {
                    "$pendingHandRaiseCount طلب مداخلة بانتظار موافقتك • $activeParticipantsCount حاضر"
                } else {
                    "إدارة الحضور، طلبات المداخلة، الكتم، والطرد أو الحظر"
                },
                accentColor = StudioEmeraldNeon,
                badgeCount = pendingHandRaiseCount,
                testTagName = "manage_sheet_moderation_btn",
                onClick = {
                    onDismiss()
                    onOpenModeration()
                },
                icon = {
                    StudioGroupCanvasIcon(
                        tint = StudioEmeraldNeon,
                        modifier = Modifier.size(21.dp)
                    )
                }
            )

            // Action 2: تنبيه عضو للدخول
            ManagementActionRowCard(
                title = "تنبيه عضو للدخول",
                subtitle = "إرسال تنبيه عاجل لعضو أو أكثر للانضمام فوراً إلى القاعة",
                accentColor = StudioGoldGlow,
                badgeCount = 0,
                testTagName = "manage_sheet_urgent_invite_btn",
                onClick = {
                    onDismiss()
                    onOpenUrgentInvite()
                },
                icon = {
                    StudioBellCanvasIcon(
                        tint = StudioGoldGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            // Action 3: تخصيص المتحدثين
            ManagementActionRowCard(
                title = "تخصيص المتحدثين",
                subtitle = "تخويل أو سحب صلاحية التحدث من الكادر التدريسي",
                accentColor = StudioCyanGlow,
                badgeCount = 0,
                testTagName = "manage_sheet_cohosts_btn",
                onClick = {
                    onDismiss()
                    onOpenCoHostManager()
                },
                icon = {
                    StudioAddSpeakerCanvasIcon(
                        tint = StudioCyanGlow,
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
    badgeCount: Int,
    testTagName: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianGlassFill,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = tajawal,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    fontFamily = tajawal,
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.68f),
                    lineHeight = 17.sp
                )
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(StudioCoralMuted),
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
// 3. FREE-FLOATING CENTRAL HOST STAGE + SILKY WAVE + FROSTED AUDIENCE CARD
// =========================================================================================

@Composable
internal fun ObsidianStudioStageBody(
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
    val tajawal = ArabicFontLoader.cachedFontFamily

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
    val anyPromotedSpeakerMicOn = promotedSpeakers.any { p ->
        if (p.userId == currentUserId) (canSpeakNow && hasAudioPermission && isLocalMicOn) else p.isMicOn
    }
    val isAnyStageVoiceActive = hostMicOn || anyPromotedSpeakerMicOn

    val hostRoleEnum = remember(hostParticipant.role) {
        runCatching { UserRole.valueOf(hostParticipant.role) }.getOrDefault(UserRole.ADMIN)
    }
    val hostPersona = remember(hostParticipant.userId, hostParticipant.gender, hostParticipant.fullName, hostRoleEnum, schoolConfig.schoolGenderType) {
        resolveSmartAvatarPersona(
            role = hostRoleEnum,
            gender = hostParticipant.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = hostParticipant.fullName
        )
    }
    val hostAvatarBadge = remember {
        DailyStatusBadgeSpec(
            label = "مشرف",
            ringColors = listOf(StudioGoldGlow, StudioEmeraldNeon),
            pillBackground = ObsidianStudioTop,
            pillBorder = StudioGoldGlow,
            pillTextColor = Color.White
        )
    }

    val listenerRows = remember(listeners) { listeners.chunked(3) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 18.dp,
            end = 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Optional Banner 1: Connection Error
        if (connectionState == AudioEngineConnectionState.ERROR) {
            item(key = "banner_connection_error") {
                StudioGlassBanner(
                    accentColor = StudioCoralMuted,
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
                StudioGlassBanner(
                    accentColor = StudioCoralMuted,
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
                StudioGlassBanner(
                    accentColor = StudioEmeraldNeon,
                    title = "أنت الآن متحدث على المنصة — يمكنك استخدام الميكروفون",
                    actionLabel = "إخفاء",
                    onAction = onDismissPromotionBanner,
                    testTagName = "studio_promoted_welcome_banner"
                )
            }
        }

        // Optional Banner 4: Missing Mic Permission (Authorized Speakers ONLY)
        if (canSpeakNow && !hasAudioPermission) {
            item(key = "banner_mic_permission") {
                StudioGlassBanner(
                    accentColor = StudioGoldGlow,
                    title = if (permissionDeniedOnce) {
                        "يلزم تفعيل إذن الميكروفون من إعدادات التطبيق للتحدث"
                    } else {
                        "امنح إذن الميكروفون ليصل صوتك بوضوح للجميع"
                    },
                    actionLabel = if (permissionDeniedOnce) "فتح الإعدادات" else "تفعيل",
                    onAction = if (permissionDeniedOnce) onOpenAppSettings else onRequestMicPermission,
                    testTagName = "studio_grant_mic_permission_btn"
                )
            }
        }

        // HERO: Free-Floating Central Host Stage (NO white card, NO black equalizer box!)
        item(key = "floating_central_host_stage") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("obsidian_central_host_stage"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Free-Floating Host Avatar + Concentric Halos + Burnished Golden Crown
                Box(
                    modifier = Modifier.size(152.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HostConcentricHaloCanvas(
                        isMicOn = hostMicOn,
                        isHost = true,
                        masterPhaseState = masterPhaseState,
                        modifier = Modifier.fillMaxSize()
                    )

                    SmartWelcomeProfileAvatar(
                        photoSource = hostParticipant.avatarUrl,
                        contentDescription = hostParticipant.fullName,
                        persona = hostPersona,
                        statusBadge = hostAvatarBadge,
                        onClick = { if (isPrincipalOrCreator) onOpenModerationForParticipant() },
                        avatarSize = 94.dp,
                        showStatusBadge = false
                    )

                    // Sculpted Burnished Golden Crown perched cleanly atop the Host rim
                    SculptedCrownCanvasIcon(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = 11.dp)
                            .size(30.dp)
                    )
                }

                // Host Name in crisp white Tajawal
                Text(
                    text = if (isSelfHost) "${hostParticipant.fullName} (أنت)" else hostParticipant.fullName,
                    fontFamily = tajawal,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Slim Frosted Glass Status Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianGlassFill,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hostMicOn) StudioEmeraldNeon.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        StudioMicCanvasIcon(
                            isMicOn = hostMicOn,
                            tint = if (hostMicOn) StudioEmeraldNeon else Color(0xFFFCA5A5),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (hostMicOn) "مشرف البث • الميكروفون مفتوح" else "مشرف البث • مكتوم",
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hostMicOn) Color(0xFFD1FAE5) else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Integrated Silky Studio Sine Waves floating seamlessly beneath the Host pill
                SilkyStudioSineWavesCanvas(
                    isActive = isAnyStageVoiceActive,
                    masterPhaseState = masterPhaseState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(top = 4.dp)
                        .testTag("silky_studio_sine_waves")
                )
            }
        }

        // Promoted Speakers Row (appears cleanly when any hand-raiser / co-host is on stage)
        if (promotedSpeakers.isNotEmpty()) {
            item(key = "promoted_speakers_section") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMicCanvasIcon(
                            isMicOn = true,
                            tint = StudioCyanGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "المتحدثون على المنصة (${promotedSpeakers.size})",
                            fontFamily = tajawal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(promotedSpeakers, key = { "spk_${it.userId}" }) { speaker ->
                            val isSelf = speaker.userId == currentUserId
                            val micOn = if (isSelf) (canSpeakNow && hasAudioPermission && isLocalMicOn) else speaker.isMicOn
                            PromotedSpeakerFloatingTile(
                                speaker = speaker,
                                isSelf = isSelf,
                                isMicOn = micOn,
                                schoolConfig = schoolConfig,
                                masterPhaseState = masterPhaseState,
                                onClick = { if (isPrincipalOrCreator) onOpenModerationForParticipant() }
                            )
                        }
                    }
                }
            }
        }

        // Host-Only Quick Hand-Raise Approval Strip
        if (isPrincipalOrCreator && handRaisers.isNotEmpty()) {
            item(key = "host_hand_raise_queue") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StudioGoldGlow.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, StudioGoldGlow.copy(alpha = 0.36f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("host_hand_raise_queue_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            StudioHandRaiseCanvasIcon(
                                tint = StudioGoldGlow,
                                isRaised = true,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "طلبات المداخلة الصوتية (${handRaisers.size})",
                                fontFamily = tajawal,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StudioGoldGlow
                            )
                        }

                        handRaisers.forEach { requester ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = requester.fullName,
                                    fontFamily = tajawal,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = { onGrantSpeak(requester) },
                                    shape = RoundedCornerShape(50),
                                    color = StudioEmeraldNeon,
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("stage_approve_hand_${requester.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp),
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
                                    color = StudioCoralMuted.copy(alpha = 0.24f),
                                    border = BorderStroke(0.8.dp, StudioCoralMuted.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("stage_decline_hand_${requester.userId}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "رفض",
                                            fontFamily = tajawal,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFCA5A5),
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

        // Translucent Frosted Glass Audience Card ("المستمعون في القاعة")
        item(key = "frosted_glass_audience_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianGlassFill,
                border = BorderStroke(1.dp, ObsidianGlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("frosted_glass_audience_card")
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioGroupCanvasIcon(
                                tint = StudioCyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "المستمعون في القاعة (${listeners.size})",
                                fontFamily = tajawal,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }

                        Text(
                            text = room.audienceDisplayLabel,
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.60f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (listeners.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "بانتظار انضمام المستمعين إلى القاعة...",
                                fontFamily = tajawal,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.56f),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            listenerRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { listener ->
                                        AudienceMemberGridTile(
                                            participant = listener,
                                            isSelf = listener.userId == currentUserId,
                                            hasRaisedHand = room.hasRaisedHand(listener.userId),
                                            isMuted = room.isUserMuted(listener.userId),
                                            schoolConfig = schoolConfig,
                                            onClick = { if (isPrincipalOrCreator) onOpenModerationForParticipant() },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowItems.size) {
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

@Composable
private fun StudioGlassBanner(
    accentColor: Color,
    title: String,
    actionLabel: String?,
    onAction: () -> Unit,
    testTagName: String
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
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
                color = Color.White,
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
private fun PromotedSpeakerFloatingTile(
    speaker: LiveRoomParticipant,
    isSelf: Boolean,
    isMicOn: Boolean,
    schoolConfig: SchoolConfig,
    masterPhaseState: State<Float>,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val roleEnum = remember(speaker.role) {
        runCatching { UserRole.valueOf(speaker.role) }.getOrDefault(UserRole.TEACHER)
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
            ringColors = listOf(StudioCyanGlow, StudioEmeraldNeon),
            pillBackground = ObsidianStudioTop,
            pillBorder = StudioCyanGlow,
            pillTextColor = Color.White
        )
    }

    Column(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(82.dp),
            contentAlignment = Alignment.Center
        ) {
            HostConcentricHaloCanvas(
                isMicOn = isMicOn,
                isHost = false,
                masterPhaseState = masterPhaseState,
                modifier = Modifier.fillMaxSize()
            )
            SmartWelcomeProfileAvatar(
                photoSource = speaker.avatarUrl,
                contentDescription = speaker.fullName,
                persona = persona,
                statusBadge = badge,
                onClick = onClick,
                avatarSize = 54.dp,
                showStatusBadge = false
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-8).dp, y = (-8).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isMicOn) StudioEmeraldNeon else StudioCoralMuted),
                contentAlignment = Alignment.Center
            ) {
                StudioMicCanvasIcon(
                    isMicOn = isMicOn,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        Text(
            text = if (isSelf) "${speaker.fullName} (أنت)" else speaker.fullName,
            fontFamily = tajawal,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AudienceMemberGridTile(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    hasRaisedHand: Boolean,
    isMuted: Boolean,
    schoolConfig: SchoolConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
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
    val badge = remember(hasRaisedHand, isMuted) {
        DailyStatusBadgeSpec(
            label = roleEnum.arabicTitle,
            ringColors = when {
                hasRaisedHand -> listOf(StudioGoldGlow, Color(0xFFFEF08A))
                isMuted -> listOf(StudioCoralMuted, Color(0xFFFCA5A5))
                else -> listOf(Color.White.copy(alpha = 0.25f), StudioCyanGlow.copy(alpha = 0.35f))
            },
            pillBackground = ObsidianStudioTop,
            pillBorder = Color.White.copy(alpha = 0.3f),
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
        Box(contentAlignment = Alignment.Center) {
            SmartWelcomeProfileAvatar(
                photoSource = participant.avatarUrl,
                contentDescription = participant.fullName,
                persona = persona,
                statusBadge = badge,
                onClick = onClick,
                avatarSize = 48.dp,
                showStatusBadge = false
            )
            if (hasRaisedHand) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(StudioGoldGlow),
                    contentAlignment = Alignment.Center
                ) {
                    StudioHandRaiseCanvasIcon(
                        tint = Color(0xFF231602),
                        isRaised = true,
                        modifier = Modifier.size(11.dp)
                    )
                }
            } else if (isMuted) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(StudioCoralMuted),
                    contentAlignment = Alignment.Center
                ) {
                    StudioMicCanvasIcon(
                        isMicOn = false,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        Text(
            text = if (isSelf) "${participant.fullName} (أنت)" else participant.fullName,
            fontFamily = tajawal,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// =========================================================================================
// 4. FLOATING SCULPTED ORB DOCK (SLIM REACTION STRIP + 4 CIRCULAR GLOSSY ORBS)
// =========================================================================================

@Composable
internal fun FloatingSculptedOrbDock(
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
    onSendReaction: (StudioReactionType) -> Unit,
    onRequestEndOrLeave: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("floating_sculpted_orb_dock"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Slim Integrated Frosted Glass Reaction Strip (3 Glossy Glass Beads)
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF0A1D1B).copy(alpha = 0.80f),
            border = BorderStroke(1.dp, ObsidianGlassBorder),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تفاعل صامت",
                    fontFamily = tajawal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    softWrap = false
                )
                SculptedReactionOrbButton(
                    type = StudioReactionType.CLAP,
                    onClick = { onSendReaction(StudioReactionType.CLAP) }
                )
                SculptedReactionOrbButton(
                    type = StudioReactionType.STAR,
                    onClick = { onSendReaction(StudioReactionType.STAR) }
                )
                SculptedReactionOrbButton(
                    type = StudioReactionType.LIKE,
                    onClick = { onSendReaction(StudioReactionType.LIKE) }
                )
            }
        }

        // Main Floating Frosted Glass Capsule with Sculpted Circular Orbs
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color(0xFF0A1E1C).copy(alpha = 0.90f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ORB 1: Primary Mic Orb (Authorized Speakers ONLY) OR Hand-Raise Orb (Listeners ONLY — ZERO Mic!)
                if (canSpeakNow) {
                    val micOrbColors = when {
                        !hasAudioPermission -> listOf(Color(0xFFFEF08A), StudioGoldGlow, Color(0xFFB45309))
                        isLocalMicOn -> listOf(Color(0xFF6EE7B7), StudioEmeraldNeon, Color(0xFF047857))
                        else -> listOf(Color(0xFFFDA4AF), StudioCoralMuted, Color(0xFF881337))
                    }
                    val micGlow = when {
                        !hasAudioPermission -> StudioGoldGlow
                        isLocalMicOn -> StudioEmeraldNeon
                        else -> StudioCoralMuted
                    }
                    val micSingleWord = when {
                        !hasAudioPermission -> "تفعيل"
                        isLocalMicOn -> "الميكروفون"
                        else -> "مكتوم"
                    }

                    DockOrbColumn(label = micSingleWord) {
                        SculptedOrbButton(
                            orbSize = 58.dp,
                            orbColors = micOrbColors,
                            glowColor = micGlow,
                            borderColor = Color.White.copy(alpha = 0.42f),
                            contentDescriptionText = micSingleWord,
                            testTagName = "studio_mic_toggle_orb_btn",
                            onClick = onToggleMic
                        ) {
                            SculptedMicCanvasIcon(
                                isMicOn = hasAudioPermission && isLocalMicOn,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }
                } else {
                    val handOrbColors = when {
                        isMutedByAdmin -> listOf(Color(0xFF64748B), Color(0xFF334155), Color(0xFF1E293B))
                        hasSelfRaisedHand -> listOf(Color(0xFFFEF08A), StudioGoldGlow, Color(0xFFB45309))
                        else -> listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF064E3B))
                    }
                    val handSingleWord = when {
                        isMutedByAdmin -> "مكتوم"
                        hasSelfRaisedHand -> "بانتظار"
                        else -> "مداخلة"
                    }

                    DockOrbColumn(label = handSingleWord) {
                        SculptedOrbButton(
                            orbSize = 56.dp,
                            orbColors = handOrbColors,
                            glowColor = if (hasSelfRaisedHand) StudioGoldGlow else StudioEmeraldNeon,
                            borderColor = Color.White.copy(alpha = 0.36f),
                            contentDescriptionText = if (hasSelfRaisedHand) "إلغاء رفع اليد" else "رفع اليد للمداخلة",
                            testTagName = "studio_raise_hand_orb_btn",
                            enabled = !isMutedByAdmin,
                            onClick = onToggleRaiseHand
                        ) {
                            SculptedHandRaiseCanvasIcon(
                                isRaised = hasSelfRaisedHand,
                                masterPhaseState = masterPhaseState,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // ORB 2: Audio Route Orb (Silver-Blue Glass)
                val routeSingleWord = when (activeAudioRoute) {
                    BroadcastAudioRoute.SPEAKER -> "مكبّر"
                    BroadcastAudioRoute.EARPIECE -> "سماعة"
                    BroadcastAudioRoute.BLUETOOTH -> "بلوتوث"
                }
                DockOrbColumn(label = routeSingleWord) {
                    SculptedOrbButton(
                        orbSize = 50.dp,
                        orbColors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0C4A6E)),
                        glowColor = StudioCyanGlow,
                        borderColor = Color(0xFFBAE6FD).copy(alpha = 0.42f),
                        contentDescriptionText = "تغيير مخرج الصوت: $routeSingleWord",
                        testTagName = "studio_audio_route_orb_btn",
                        onClick = onCycleAudioRoute
                    ) {
                        SculptedAudioRouteCanvasIcon(
                            route = activeAudioRoute,
                            masterPhaseState = masterPhaseState,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                // ORB 3: Moderation Shield Orb (Principal / Host ONLY)
                if (isPrincipalOrCreator) {
                    DockOrbColumn(label = "الرقابة") {
                        Box(contentAlignment = Alignment.Center) {
                            SculptedOrbButton(
                                orbSize = 50.dp,
                                orbColors = listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A)),
                                glowColor = StudioGoldGlow,
                                borderColor = StudioGoldGlow.copy(alpha = 0.55f),
                                contentDescriptionText = "المشاركون والرقابة",
                                testTagName = "studio_moderation_orb_btn",
                                onClick = onOpenModeration
                            ) {
                                SculptedShieldCanvasIcon(
                                    masterPhaseState = masterPhaseState,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            if (pendingHandRaiseCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(StudioCoralMuted),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pendingHandRaiseCount.coerceAtMost(99).toString(),
                                        fontFamily = tajawal,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // ORB 4: End / Leave Crimson Orb
                val exitSingleWord = if (isPrincipalOrCreator) "إنهاء" else "مغادرة"
                DockOrbColumn(label = exitSingleWord) {
                    SculptedOrbButton(
                        orbSize = 50.dp,
                        orbColors = listOf(Color(0xFFFB7185), StudioCoralMuted, Color(0xFF881337)),
                        glowColor = StudioCoralMuted,
                        borderColor = Color(0xFFFECDD3).copy(alpha = 0.42f),
                        contentDescriptionText = if (isPrincipalOrCreator) "إنهاء البث" else "مغادرة البث",
                        testTagName = "studio_end_or_leave_orb_btn",
                        onClick = onRequestEndOrLeave
                    ) {
                        SculptedEndOrLeaveCanvasIcon(
                            isEndBroadcast = isPrincipalOrCreator,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockOrbColumn(
    label: String,
    orb: @Composable () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        orb()
        Text(
            text = label,
            fontFamily = tajawal,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            softWrap = false
        )
    }
}
