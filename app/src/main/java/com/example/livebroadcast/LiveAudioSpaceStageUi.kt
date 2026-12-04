package com.example.livebroadcast

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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

internal enum class AudioEngineConnectionState {
    CONNECTING,
    CONNECTED,
    ERROR
}

/**
 * Glassmorphic Studio Top Bar with:
 * - Broadcast title, pulsing LIVE badge, live attendance counter, and audience label
 * - Canvas Audio Signal Quality indicator + Arabic status ("متصل بجودة عالية" / "جارٍ تثبيت الصوت...")
 * - Compact End/Leave button & Host moderation/invite/delegate strip (all Canvas icons, Tajawal font)
 */
@Composable
internal fun SpatialStudioTopBar(
    room: LiveAudioRoom,
    isPrincipalOrCreator: Boolean,
    canSpeakNow: Boolean,
    pendingHandRaiseCount: Int,
    connectionState: AudioEngineConnectionState,
    combinedAudioLevel: Float,
    isDark: Boolean,
    onOpenModeration: () -> Unit,
    onOpenUrgentInvite: () -> Unit,
    onOpenCoHostManager: () -> Unit,
    onRequestEndOrLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val glassBg = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xE6071822),
                Color(0xCC0A2422)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF0054738),
                Color(0xE80A684E)
            )
        )
    }

    val signalLabel = when (connectionState) {
        AudioEngineConnectionState.CONNECTED -> "متصل بجودة عالية"
        AudioEngineConnectionState.CONNECTING -> "جارٍ تثبيت الصوت..."
        AudioEngineConnectionState.ERROR -> "انقطع الاتصال الصوتي"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(glassBg)
            .statusBarsPadding()
            .testTag("spatial_studio_top_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Pulsing LIVE badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFEF4444).copy(alpha = 0.28f),
                        border = BorderStroke(0.9.dp, Color(0xFFFCA5A5).copy(alpha = 0.78f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            PulsingLiveDotCanvas(size = 8.dp)
                            Text(
                                text = "مباشر",
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Live attendance counter pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.26f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StudioGroupCanvasIcon(tint = StudioCyanGlow, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${room.activeParticipants.size.coerceAtLeast(1)} حاضر",
                                fontFamily = tajawal,
                                fontSize = 10.5.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Signal quality indicator pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(
                            0.8.dp,
                            when (connectionState) {
                                AudioEngineConnectionState.CONNECTED -> StudioEmeraldNeon.copy(alpha = 0.65f)
                                AudioEngineConnectionState.CONNECTING -> StudioGoldGlow.copy(alpha = 0.65f)
                                AudioEngineConnectionState.ERROR -> StudioCoralMuted.copy(alpha = 0.75f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            StudioSignalQualityCanvas(
                                connectionState = connectionState,
                                audioLevel = combinedAudioLevel,
                                modifier = Modifier.size(width = 16.dp, height = 11.dp)
                            )
                            Text(
                                text = signalLabel,
                                fontFamily = tajawal,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.94f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Title + audience label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.title,
                        fontFamily = tajawal,
                        fontSize = 15.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioGoldGlow.copy(alpha = 0.20f),
                        border = BorderStroke(0.75.dp, StudioGoldGlow.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = when {
                                isPrincipalOrCreator -> "مشرف البث"
                                canSpeakNow -> "متحدث على المنصة"
                                else -> room.audienceDisplayLabel
                            },
                            fontFamily = tajawal,
                            fontSize = 10.sp,
                            color = BroadcastGoldLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Compact End / Leave button
            Surface(
                onClick = onRequestEndOrLeave,
                shape = RoundedCornerShape(13.dp),
                color = if (isPrincipalOrCreator) BroadcastCoralEnd else Color.White.copy(alpha = 0.16f),
                border = BorderStroke(
                    0.9.dp,
                    if (isPrincipalOrCreator) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.32f)
                ),
                modifier = Modifier
                    .height(38.dp)
                    .testTag(if (isPrincipalOrCreator) "room_end_broadcast_button" else "room_leave_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isPrincipalOrCreator) {
                        StudioEndCallCanvasIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                    } else {
                        StudioLeaveDoorCanvasIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = if (isPrincipalOrCreator) "إنهاء" else "مغادرة",
                        fontFamily = tajawal,
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        softWrap = false
                    )
                }
            }
        }

        // Principal / Creator Studio Control Strip
        if (isPrincipalOrCreator) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1) Participants & Moderation + Hand Raise Badge
                Surface(
                    onClick = onOpenModeration,
                    shape = RoundedCornerShape(11.dp),
                    color = if (pendingHandRaiseCount > 0) BroadcastGoldAccent.copy(alpha = 0.34f)
                    else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        if (pendingHandRaiseCount > 0) 1.1.dp else 0.85.dp,
                        BroadcastGoldLight.copy(alpha = if (pendingHandRaiseCount > 0) 0.95f else 0.55f)
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("room_participants_moderation_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StudioShieldCanvasIcon(tint = BroadcastGoldLight, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (pendingHandRaiseCount > 0) {
                                "الطلبات والرقابة ($pendingHandRaiseCount)"
                            } else {
                                "المشاركون والرقابة (${room.activeParticipants.size})"
                            },
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                    }
                }

                // 2) Urgent Member Invite
                Surface(
                    onClick = onOpenUrgentInvite,
                    shape = RoundedCornerShape(11.dp),
                    color = BroadcastGoldAccent.copy(alpha = 0.24f),
                    border = BorderStroke(0.85.dp, BroadcastGoldLight.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("room_urgent_invite_member_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StudioBellCanvasIcon(tint = BroadcastGoldLight, modifier = Modifier.size(15.dp))
                        Text(
                            text = "تنبيه عضو للدخول",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                    }
                }

                // 3) Delegate Co-Host
                Surface(
                    onClick = onOpenCoHostManager,
                    shape = RoundedCornerShape(11.dp),
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.34f)),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("room_delegate_cohost_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StudioAddSpeakerCanvasIcon(tint = BroadcastMintSoft, modifier = Modifier.size(15.dp))
                        Text(
                            text = "تخويل متحدث",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = StudioCyanGlow.copy(alpha = if (isDark) 0.24f else 0.30f)
        )
    }
}

/**
 * Spatial Technical Broadcast Studio Stage:
 * - SpatialAcousticStage backdrop with perspective floor grid & soft overhead spotlights
 * - ElevatedSpeakerStage: tilted primary Host pedestal + animated promoted speakers stage
 * - LiveStudioEqualizerCanvas: central glass spectrum bars with reflection
 * - Instant hand-raise moderation queue & organized listeners gallery
 */
@Composable
internal fun LiveAudioSpaceStageBody(
    room: LiveAudioRoom,
    currentUserId: String,
    schoolConfig: SchoolConfig,
    isPrincipalOrCreator: Boolean,
    canSpeakNow: Boolean,
    hasAudioPermission: Boolean,
    permissionDeniedOnce: Boolean,
    isLocalMicOn: Boolean,
    isLocalSpeaking: Boolean,
    isRemoteAudioActive: Boolean,
    localAudioLevel: Float,
    remoteAudioLevel: Float,
    connectionState: AudioEngineConnectionState,
    connectionErrorText: String?,
    showPromotionBanner: Boolean,
    onDismissPromotionBanner: () -> Unit,
    onRetryConnection: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onGrantSpeak: (LiveRoomParticipant) -> Unit,
    onDeclineSpeakRequest: (LiveRoomParticipant) -> Unit,
    onOpenModerationForParticipant: (LiveRoomParticipant) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val tajawal = ArabicFontLoader.cachedFontFamily
    val combinedEnergy = maxOf(localAudioLevel, remoteAudioLevel)

    val allParticipants = remember(
        room.activeParticipants,
        room.hostId,
        room.hostName,
        room.coHosts,
        room.mutedUserIds
    ) {
        val list = room.activeParticipants.values.toMutableList()
        if (room.hostId.isNotBlank() && list.none { it.userId == room.hostId }) {
            list.add(
                LiveRoomParticipant(
                    userId = room.hostId,
                    fullName = room.hostName.ifBlank { "مشرف البث" },
                    role = UserRole.ADMIN.name,
                    gender = "",
                    avatarUrl = "",
                    isMicOn = true,
                    isSpeaking = false
                )
            )
        }
        list
    }

    val hostParticipant = remember(allParticipants, room.hostId) {
        allParticipants.firstOrNull { it.userId == room.hostId }
            ?: allParticipants.firstOrNull { it.role.equals(UserRole.ADMIN.name, ignoreCase = true) }
    }

    val promotedSpeakers = remember(allParticipants, hostParticipant, room.hostId, room.coHosts, room.mutedUserIds) {
        allParticipants.filter { p ->
            p.userId != hostParticipant?.userId &&
                !room.isUserMuted(p.userId) &&
                room.canParticipantSpeak(p.userId, p.role)
        }.sortedBy { it.joinedAt }
    }

    val handRaiseQueue = remember(allParticipants, room.handRaisedUserIds, room.mutedUserIds, room.hostId, room.coHosts) {
        allParticipants.filter { p ->
            room.hasRaisedHand(p.userId) &&
                !room.canParticipantSpeak(p.userId, p.role) &&
                !room.isUserMuted(p.userId)
        }.sortedBy { it.joinedAt }
    }

    val listeners = remember(allParticipants, hostParticipant, promotedSpeakers, room.handRaisedUserIds) {
        val speakerIds = buildSet {
            hostParticipant?.userId?.let { add(it) }
            promotedSpeakers.forEach { add(it.userId) }
        }
        allParticipants
            .filterNot { speakerIds.contains(it.userId) }
            .sortedWith(
                compareByDescending<LiveRoomParticipant> { room.hasRaisedHand(it.userId) }
                    .thenBy { it.fullName }
            )
    }

    val isSelfActivelyTransmitting = canSpeakNow && hasAudioPermission && isLocalMicOn &&
        (isLocalSpeaking || localAudioLevel > 0.045f)

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: Spatial studio backdrop with spotlights & vanishing perspective floor grid
        SpatialStudioFloorAndSpotlightsCanvas(
            isDark = isDark,
            audioEnergy = combinedEnergy,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: Scrollable Spatial Studio Content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("live_space_stage_lazy_column"),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) Promoted Student Welcome Toast / Banner inside the Stage
            if (showPromotionBanner) {
                item(key = "promoted_welcome_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color(0xCC064E3B) else Color(0xFF047857),
                        border = BorderStroke(1.2.dp, StudioGoldGlow.copy(alpha = 0.85f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("promoted_speaker_welcome_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(StudioGoldGlow.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                StudioMicCanvasIcon(
                                    isMicOn = true,
                                    tint = BroadcastGoldLight,
                                    audioLevel = localAudioLevel,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "أنت الآن على المنصة — ميكروفونك مفتوح وصوتك مسموع",
                                fontFamily = tajawal,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismissPromotionBanner),
                                contentAlignment = Alignment.Center
                            ) {
                                StudioCloseCanvasIcon(tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // 2) Connection Error / Permission Notice Banners (only when needed)
            if (connectionState == AudioEngineConnectionState.ERROR) {
                item(key = "connection_error_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xCC3B1116) else Color(0xFFFEE2E2),
                        border = BorderStroke(1.dp, StudioCoralMuted.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_engine_status_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioBlockCanvasIcon(tint = StudioCoralMuted, modifier = Modifier.size(20.dp))
                            Text(
                                text = connectionErrorText ?: "تعذّر تثبيت الاتصال الصوتي — يرجى إعادة المحاولة",
                                fontFamily = tajawal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFECACA) else Color(0xFF991B1B),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = onRetryConnection,
                                shape = RoundedCornerShape(10.dp),
                                color = StudioCoralMuted
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    StudioRefreshCanvasIcon(tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "إعادة",
                                        fontFamily = tajawal,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (canSpeakNow && !hasAudioPermission) {
                item(key = "speaker_mic_permission_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xCC2C2108) else Color(0xFFFFFBEB),
                        border = BorderStroke(1.1.dp, StudioGoldGlow.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speaker_mic_permission_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioMicCanvasIcon(
                                isMicOn = false,
                                tint = BroadcastGoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "فعّل إذن الميكروفون للتحدث على المنصة",
                                    fontFamily = tajawal,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) BroadcastGoldLight else Color(0xFF78350F)
                                )
                                Text(
                                    text = "تستمع للبث الآن — امنح إذن الميكروفون ليصل صوتك فوراً.",
                                    fontFamily = tajawal,
                                    fontSize = 11.sp,
                                    color = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF92400E)
                                )
                            }
                            Button(
                                onClick = { if (permissionDeniedOnce) onOpenAppSettings() else onRequestMicPermission() },
                                colors = ButtonDefaults.buttonColors(containerColor = BroadcastRichEmerald),
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (permissionDeniedOnce) "الإعدادات" else "تفعيل",
                                    fontFamily = tajawal,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 3) ElevatedSpeakerStage: Primary Host / Teacher Pedestal
            if (hostParticipant != null) {
                item(key = "elevated_host_pedestal") {
                    val isSelfHost = hostParticipant.userId == currentUserId
                    val hostMicOn = if (isSelfHost) (canSpeakNow && hasAudioPermission && isLocalMicOn) else hostParticipant.isMicOn
                    val hostAudioLevel = if (isSelfHost) localAudioLevel else remoteAudioLevel
                    val hostSpeaking = if (isSelfHost) {
                        hostMicOn && (isLocalSpeaking || localAudioLevel > 0.045f)
                    } else {
                        hostMicOn && (hostParticipant.isSpeaking || isRemoteAudioActive || remoteAudioLevel > 0.035f)
                    }

                    ElevatedHostPedestalCard(
                        participant = hostParticipant,
                        isSelf = isSelfHost,
                        isMicOn = hostMicOn,
                        isSpeaking = hostSpeaking,
                        audioLevel = hostAudioLevel,
                        showClearVoiceBadge = isSelfHost && isSelfActivelyTransmitting,
                        schoolConfig = schoolConfig,
                        isDark = isDark,
                        onClick = {
                            if (isPrincipalOrCreator && !isSelfHost) {
                                onOpenModerationForParticipant(hostParticipant)
                            }
                        }
                    )
                }
            }

            // 4) Promoted Speakers Stage (Approved Hand-Raisers) with smooth spring entrance
            item(key = "promoted_speakers_stage") {
                AnimatedVisibility(
                    visible = promotedSpeakers.isNotEmpty(),
                    enter = fadeIn(tween(260)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                    exit = fadeOut(tween(200)) + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .testTag("promoted_speakers_stage_container"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            StudioMicCanvasIcon(
                                isMicOn = true,
                                tint = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                                audioLevel = combinedEnergy,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "المتحدثون على المنصة (${promotedSpeakers.size})",
                                fontFamily = tajawal,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else BroadcastDeepEmerald
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(promotedSpeakers, key = { it.userId }) { speaker ->
                                val isSelf = speaker.userId == currentUserId
                                val spkMicOn = if (isSelf) (canSpeakNow && hasAudioPermission && isLocalMicOn) else speaker.isMicOn
                                val spkLevel = if (isSelf) localAudioLevel else remoteAudioLevel
                                val spkSpeaking = if (isSelf) {
                                    spkMicOn && (isLocalSpeaking || localAudioLevel > 0.045f)
                                } else {
                                    spkMicOn && (speaker.isSpeaking || remoteAudioLevel > 0.035f)
                                }
                                PromotedSpeakerPedestalTile(
                                    participant = speaker,
                                    isSelf = isSelf,
                                    isMicOn = spkMicOn,
                                    isSpeaking = spkSpeaking,
                                    audioLevel = spkLevel,
                                    schoolConfig = schoolConfig,
                                    isDark = isDark,
                                    onClick = {
                                        if (isPrincipalOrCreator && !isSelf) {
                                            onOpenModerationForParticipant(speaker)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5) Central Technical Glass Equalizer Card with Live Mirrored Reflection
            item(key = "central_studio_equalizer") {
                val eqActive = isLocalSpeaking || isRemoteAudioActive || combinedEnergy > 0.035f
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isDark) Color(0x99081B22) else Color(0xD9FFFFFF),
                    border = BorderStroke(
                        1.dp,
                        if (eqActive) StudioCyanGlow.copy(alpha = if (isDark) 0.45f else 0.50f)
                        else (if (isDark) Color.White.copy(alpha = 0.12f) else BroadcastRichEmerald.copy(alpha = 0.18f))
                    ),
                    shadowElevation = if (isDark) 2.dp else 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("central_live_studio_equalizer")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingLiveDotCanvas(size = 7.dp)
                                Text(
                                    text = when {
                                        isSelfActivelyTransmitting -> "صوتك يصل بوضوح"
                                        eqActive -> "البث الصوتي نشط الآن"
                                        connectionState == AudioEngineConnectionState.CONNECTING -> "جارٍ تهيئة قناة الصوت..."
                                        else -> "الاستوديو جاهز للاستماع"
                                    },
                                    fontFamily = tajawal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelfActivelyTransmitting) {
                                        if (isDark) StudioCyanGlow else BroadcastRichEmerald
                                    } else if (isDark) {
                                        Color.White.copy(alpha = 0.90f)
                                    } else {
                                        BroadcastDeepEmerald
                                    }
                                )
                            }

                            if (connectionState == AudioEngineConnectionState.CONNECTING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = StudioGoldGlow
                                )
                            }
                        }

                        LiveStudioEqualizerCanvas(
                            audioLevel = combinedEnergy,
                            isActive = eqActive,
                            isDark = isDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        )
                    }
                }
            }

            // 6) Live Hand-Raise Requests Strip (ONLY for Principal / Host)
            if (isPrincipalOrCreator && handRaiseQueue.isNotEmpty()) {
                item(key = "hand_raise_queue_strip") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isDark) Color(0xCC241C0A) else Color(0xFFFFFBEB),
                        border = BorderStroke(1.2.dp, StudioGoldGlow.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stage_hand_raise_queue_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                StudioHandRaiseCanvasIcon(
                                    tint = BroadcastGoldAccent,
                                    isRaised = true,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "طلبات المداخلة الصوتية (${handRaiseQueue.size})",
                                    fontFamily = tajawal,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) BroadcastGoldLight else Color(0xFF78350F)
                                )
                            }

                            handRaiseQueue.forEach { requester ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.White)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = requester.fullName,
                                        fontFamily = tajawal,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDark) Color.White else BroadcastDeepEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        onClick = { onGrantSpeak(requester) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = BroadcastRichEmerald,
                                        modifier = Modifier.testTag("stage_accept_hand_raise_${requester.userId}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            StudioCheckCanvasIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "منح الميكروفون",
                                                fontFamily = tajawal,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { onDeclineSpeakRequest(requester) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = StudioCoralMuted.copy(alpha = 0.18f),
                                        border = BorderStroke(0.8.dp, StudioCoralMuted.copy(alpha = 0.48f)),
                                        modifier = Modifier.testTag("stage_decline_hand_raise_${requester.userId}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            StudioCloseCanvasIcon(
                                                tint = if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7) Audience / Listeners Section Header
            item(key = "listeners_section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioGroupCanvasIcon(
                            tint = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "المستمعون في القاعة (${listeners.size})",
                            fontFamily = tajawal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color.White else BroadcastDeepEmerald
                        )
                    }
                    Text(
                        text = if (isPrincipalOrCreator) "اضغط للتحكّم" else "وضع الاستماع المباشر",
                        fontFamily = tajawal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color.White.copy(alpha = 0.65f) else BroadcastDeepEmerald.copy(alpha = 0.68f)
                    )
                }
            }

            if (listeners.isEmpty()) {
                item(key = "listeners_empty_state") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.80f),
                        border = BorderStroke(
                            0.85.dp,
                            if (isDark) Color.White.copy(alpha = 0.12f) else BroadcastRichEmerald.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "المشاركون المستمعون سيظهرون هنا فور انضمامهم لغرفة البث.",
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            color = if (isDark) Color.White.copy(alpha = 0.72f) else BroadcastDeepEmerald.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp)
                        )
                    }
                }
            } else {
                val listenerRows = listeners.chunked(3)
                items(
                    items = listenerRows,
                    key = { row -> row.joinToString("_") { it.userId } }
                ) { rowParticipants ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowParticipants.forEach { listener ->
                            ListenerGridCard(
                                participant = listener,
                                isSelf = listener.userId == currentUserId,
                                hasRaisedHand = room.hasRaisedHand(listener.userId),
                                isMuted = room.isUserMuted(listener.userId),
                                schoolConfig = schoolConfig,
                                isDark = isDark,
                                onClick = {
                                    if (isPrincipalOrCreator && listener.userId != currentUserId) {
                                        onOpenModerationForParticipant(listener)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowParticipants.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Elevated Teacher/Host Pedestal with subtle perspective tilt via graphicsLayer,
 * depth shadow, live cyan-gold Canvas spectrum ring, and "صوتك يصل بوضوح" indicator.
 */
@Composable
private fun ElevatedHostPedestalCard(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    isMicOn: Boolean,
    isSpeaking: Boolean,
    audioLevel: Float,
    showClearVoiceBadge: Boolean,
    schoolConfig: SchoolConfig,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current.density
    val tajawal = ArabicFontLoader.cachedFontFamily
    val roleEnum = remember(participant.role) {
        runCatching { UserRole.valueOf(participant.role) }.getOrDefault(UserRole.ADMIN)
    }
    val persona = remember(participant.userId, participant.gender, participant.fullName, roleEnum) {
        resolveSmartAvatarPersona(
            role = roleEnum,
            gender = participant.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = participant.fullName
        )
    }
    val ringBadge = remember(isMicOn, isSpeaking) {
        DailyStatusBadgeSpec(
            label = "مشرف البث",
            ringColors = if (isSpeaking && isMicOn) listOf(StudioCyanGlow, StudioGoldGlow)
            else listOf(BroadcastGoldAccent, BroadcastGoldLight),
            pillBackground = BroadcastDeepEmerald,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        // Elevated perspective pedestal card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isSpeaking && isMicOn) 1.5.dp else 1.dp,
                brush = Brush.linearGradient(
                    colors = if (isSpeaking && isMicOn) {
                        listOf(StudioCyanGlow, StudioGoldGlow, StudioEmeraldNeon)
                    } else {
                        listOf(StudioGoldGlow.copy(alpha = 0.72f), StudioCyanGlow.copy(alpha = 0.35f))
                    }
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    cameraDistance = 12f * density
                    rotationX = 4.5f
                    shadowElevation = if (isDark) 18f else 14f
                }
                .clip(RoundedCornerShape(26.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(Color(0xE60B2926), Color(0xEB071A21))
                        } else {
                            listOf(Color(0xF5FFFFFF), Color(0xF0E6F7F1))
                        }
                    )
                )
                .clickable(onClick = onClick)
                .testTag("elevated_host_pedestal_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Crown Host Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BroadcastGoldAccent.copy(alpha = if (isDark) 0.24f else 0.16f),
                    border = BorderStroke(0.9.dp, StudioGoldGlow.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StudioCrownCanvasIcon(
                            tint = if (isDark) BroadcastGoldLight else Color(0xFFB45309),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "منصة مشرف البث",
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) BroadcastGoldLight else Color(0xFF92400E)
                        )
                    }
                }

                // Avatar + Live Cyan-Gold Canvas Spectrum Ring + Mic Badge
                Box(
                    modifier = Modifier.size(106.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SpeakerLiveSpectrumRingCanvas(
                        audioLevel = audioLevel,
                        isSpeaking = isSpeaking,
                        isMicOn = isMicOn,
                        isHost = true,
                        modifier = Modifier.fillMaxSize()
                    )

                    SmartWelcomeProfileAvatar(
                        photoSource = participant.avatarUrl,
                        contentDescription = participant.fullName,
                        persona = persona,
                        statusBadge = ringBadge,
                        onClick = onClick,
                        avatarSize = 72.dp,
                        showStatusBadge = false
                    )

                    // Bottom-end mic status chip
                    Surface(
                        shape = CircleShape,
                        color = if (isMicOn) StudioEmeraldNeon else StudioCoralMuted,
                        border = BorderStroke(2.dp, if (isDark) Color(0xFF071A21) else Color.White),
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StudioMicCanvasIcon(
                                isMicOn = isMicOn,
                                tint = Color.White,
                                audioLevel = audioLevel,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (isSelf) "${participant.fullName} (أنت)" else participant.fullName,
                    fontFamily = tajawal,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) Color.White else BroadcastDeepEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                // Live waveform + "صوتك يصل بوضوح" or status pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniSpeakerWaveformCanvas(
                        audioLevel = audioLevel,
                        isActive = isMicOn && isSpeaking,
                        accentColor = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                        modifier = Modifier.size(width = 48.dp, height = 16.dp)
                    )
                    Text(
                        text = when {
                            showClearVoiceBadge -> "صوتك يصل بوضوح"
                            isMicOn && isSpeaking -> "يتحدث الآن على المنصة"
                            isMicOn -> "الميكروفون مفتوح"
                            else -> "الميكروفون مكتوم"
                        },
                        fontFamily = tajawal,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            showClearVoiceBadge || (isMicOn && isSpeaking) -> if (isDark) StudioCyanGlow else BroadcastRichEmerald
                            !isMicOn -> if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                            else -> if (isDark) Color.White.copy(alpha = 0.78f) else BroadcastDeepEmerald.copy(alpha = 0.78f)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Promoted Speaker Pedestal Tile (Approved Hand-Raisers) with glowing border,
 * "متحدث الآن" badge, and live waveform bar beneath the name.
 */
@Composable
private fun PromotedSpeakerPedestalTile(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    isMicOn: Boolean,
    isSpeaking: Boolean,
    audioLevel: Float,
    schoolConfig: SchoolConfig,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val roleEnum = remember(participant.role) {
        runCatching { UserRole.valueOf(participant.role) }.getOrDefault(UserRole.STUDENT)
    }
    val persona = remember(participant.userId, participant.gender, participant.fullName, roleEnum) {
        resolveSmartAvatarPersona(
            role = roleEnum,
            gender = participant.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = participant.fullName
        )
    }
    val ringBadge = remember(isMicOn, isSpeaking) {
        DailyStatusBadgeSpec(
            label = "متحدث الآن",
            ringColors = if (isMicOn && isSpeaking) listOf(StudioCyanGlow, StudioEmeraldNeon)
            else listOf(StudioGoldGlow, BroadcastGoldLight),
            pillBackground = BroadcastDeepEmerald,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) Color(0xCC0C2825) else Color(0xF2FFFFFF),
        border = BorderStroke(
            width = if (isMicOn && isSpeaking) 1.4.dp else 1.dp,
            color = if (isMicOn && isSpeaking) StudioCyanGlow.copy(alpha = 0.85f)
            else StudioEmeraldNeon.copy(alpha = 0.45f)
        ),
        shadowElevation = 4.dp,
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
            .testTag("promoted_speaker_tile_${participant.userId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = StudioEmeraldNeon.copy(alpha = if (isDark) 0.24f else 0.14f)
            ) {
                Text(
                    text = if (isSelf && isMicOn && isSpeaking) "صوتك يصل بوضوح" else "متحدث الآن",
                    fontFamily = tajawal,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                SpeakerLiveSpectrumRingCanvas(
                    audioLevel = audioLevel,
                    isSpeaking = isSpeaking,
                    isMicOn = isMicOn,
                    isHost = false,
                    modifier = Modifier.fillMaxSize()
                )
                SmartWelcomeProfileAvatar(
                    photoSource = participant.avatarUrl,
                    contentDescription = participant.fullName,
                    persona = persona,
                    statusBadge = ringBadge,
                    onClick = onClick,
                    avatarSize = 50.dp,
                    showStatusBadge = false
                )
                Surface(
                    shape = CircleShape,
                    color = if (isMicOn) StudioEmeraldNeon else StudioCoralMuted,
                    border = BorderStroke(1.6.dp, if (isDark) Color(0xFF0C2825) else Color.White),
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioMicCanvasIcon(
                            isMicOn = isMicOn,
                            tint = Color.White,
                            audioLevel = audioLevel,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Text(
                text = if (isSelf) "${participant.fullName} (أنت)" else participant.fullName,
                fontFamily = tajawal,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) Color.White else BroadcastDeepEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            MiniSpeakerWaveformCanvas(
                audioLevel = audioLevel,
                isActive = isMicOn && isSpeaking,
                accentColor = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(14.dp)
            )
        }
    }
}

@Composable
private fun ListenerGridCard(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    hasRaisedHand: Boolean,
    isMuted: Boolean,
    schoolConfig: SchoolConfig,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val roleEnum = remember(participant.role) {
        runCatching { UserRole.valueOf(participant.role) }.getOrDefault(UserRole.STUDENT)
    }
    val persona = remember(participant.userId, participant.gender, participant.fullName, roleEnum) {
        resolveSmartAvatarPersona(
            role = roleEnum,
            gender = participant.gender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = participant.fullName
        )
    }
    val ringBadge = remember(hasRaisedHand, isMuted) {
        DailyStatusBadgeSpec(
            label = if (hasRaisedHand) "يطلب التحدث" else "مستمع",
            ringColors = when {
                hasRaisedHand -> listOf(BroadcastGoldAccent, BroadcastGoldLight)
                isMuted -> listOf(BroadcastCoralEnd, Color(0xFFFCA5A5))
                else -> listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1))
            },
            pillBackground = BroadcastDeepEmerald,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            hasRaisedHand -> if (isDark) Color(0xCC28200D) else Color(0xFFFFFBEB)
            isDark -> Color(0x990B1F22)
            else -> Color(0xE6FFFFFF)
        },
        border = BorderStroke(
            width = if (hasRaisedHand) 1.2.dp else 0.8.dp,
            color = when {
                hasRaisedHand -> StudioGoldGlow.copy(alpha = 0.80f)
                isMuted -> StudioCoralMuted.copy(alpha = 0.45f)
                isDark -> Color.White.copy(alpha = 0.12f)
                else -> BroadcastRichEmerald.copy(alpha = 0.14f)
            }
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("listener_grid_card_${participant.userId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier.size(50.dp),
                contentAlignment = Alignment.Center
            ) {
                SmartWelcomeProfileAvatar(
                    photoSource = participant.avatarUrl,
                    contentDescription = participant.fullName,
                    persona = persona,
                    statusBadge = ringBadge,
                    onClick = onClick,
                    avatarSize = 44.dp,
                    showStatusBadge = false
                )

                if (hasRaisedHand) {
                    Surface(
                        shape = CircleShape,
                        color = BroadcastGoldAccent,
                        border = BorderStroke(1.5.dp, if (isDark) Color(0xFF28200D) else Color.White),
                        modifier = Modifier
                            .size(21.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StudioHandRaiseCanvasIcon(
                                tint = Color(0xFF1F1604),
                                isRaised = true,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = if (isSelf) "${participant.fullName} (أنت)" else participant.fullName,
                fontFamily = tajawal,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color.White else BroadcastDeepEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            if (hasRaisedHand) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BroadcastGoldAccent.copy(alpha = if (isDark) 0.28f else 0.18f)
                ) {
                    Text(
                        text = "يطلب التحدث",
                        fontFamily = tajawal,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) BroadcastGoldLight else Color(0xFF92400E),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = if (isMuted) "مكتوم" else roleEnum.arabicTitle,
                    fontFamily = tajawal,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isMuted) {
                        if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                    } else if (isDark) {
                        Color.White.copy(alpha = 0.68f)
                    } else {
                        BroadcastDeepEmerald.copy(alpha = 0.68f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Floating Deep-Glass Studio Console Dock (`navigationBarsPadding()`):
 * - Silent Canvas Reaction buttons (clap / encouragement star / like — zero emojis)
 * - Host/Speakers: Studio Mic button (pulsing emerald / coral mute), Audio Output Route button,
 *   Moderation button with pulsing count badge (Host), and Leave/End button.
 * - Listeners: Interactive Hand-Raise button ("ارفع يدك للمداخلة" / "في انتظار إذن المعلم..."),
 *   Audio Output Route button, and Leave button (ZERO mic button for listeners).
 */
@Composable
internal fun FloatingStudioConsole(
    canSpeakNow: Boolean,
    isPrincipalOrCreator: Boolean,
    isMutedByAdmin: Boolean,
    hasAudioPermission: Boolean,
    isLocalMicOn: Boolean,
    localAudioLevel: Float,
    hasSelfRaisedHand: Boolean,
    pendingHandRaiseCount: Int,
    activeAudioRoute: BroadcastAudioRoute,
    onToggleMic: () -> Unit,
    onCycleAudioRoute: () -> Unit,
    onToggleRaiseHand: () -> Unit,
    onOpenModeration: () -> Unit,
    onSendReaction: (StudioReactionType) -> Unit,
    onRequestEndOrLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val tajawal = ArabicFontLoader.cachedFontFamily

    val infinite = rememberInfiniteTransition(label = "console_badge_pulse")
    val badgeScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Silent Canvas Reactions Pill Strip
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isDark) Color(0xCC091D24) else Color(0xEBFFFFFF),
            border = BorderStroke(
                0.9.dp,
                if (isDark) StudioCyanGlow.copy(alpha = 0.28f) else BroadcastRichEmerald.copy(alpha = 0.22f)
            ),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تفاعل صامت",
                    fontFamily = tajawal,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White.copy(alpha = 0.72f) else BroadcastDeepEmerald.copy(alpha = 0.72f)
                )
                StudioReactionType.entries.forEach { reactionType ->
                    Surface(
                        onClick = { onSendReaction(reactionType) },
                        shape = CircleShape,
                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF0FDF4),
                        border = BorderStroke(
                            0.8.dp,
                            if (isDark) Color.White.copy(alpha = 0.16f) else BroadcastRichEmerald.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("studio_reaction_btn_${reactionType.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StudioReactionCanvasIcon(
                                type = reactionType,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Main Floating Deep-Glass Console Bar
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) Color(0xE8081C22) else Color(0xF5FFFFFF),
            border = BorderStroke(
                1.1.dp,
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(StudioCyanGlow.copy(alpha = 0.42f), StudioGoldGlow.copy(alpha = 0.30f))
                    } else {
                        listOf(BroadcastRichEmerald.copy(alpha = 0.30f), BroadcastGoldAccent.copy(alpha = 0.35f))
                    }
                )
            ),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_audio_arabic_bottom_dock")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canSpeakNow) {
                    // 1) Studio Microphone Button (Active emerald / Muted coral red)
                    val micActive = hasAudioPermission && isLocalMicOn
                    Surface(
                        onClick = onToggleMic,
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            !hasAudioPermission -> BroadcastGoldAccent
                            micActive -> BroadcastRichEmerald
                            else -> StudioCoralMuted
                        },
                        border = BorderStroke(
                            1.1.dp,
                            when {
                                micActive -> StudioCyanGlow.copy(alpha = 0.78f)
                                !hasAudioPermission -> BroadcastGoldLight
                                else -> Color(0xFFFCA5A5).copy(alpha = 0.75f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("arabic_dock_mic_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            StudioMicCanvasIcon(
                                isMicOn = micActive,
                                tint = if (!hasAudioPermission) Color(0xFF1F1604) else Color.White,
                                audioLevel = localAudioLevel,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !hasAudioPermission -> "تفعيل الميكروفون"
                                    micActive -> "الميكروفون مفتوح"
                                    else -> "مكتوم"
                                },
                                fontFamily = tajawal,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (!hasAudioPermission) Color(0xFF1F1604) else Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2) Audio Output Route Button (Speaker / Earpiece / Bluetooth)
                    Surface(
                        onClick = onCycleAudioRoute,
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF103134) else Color(0xFFE6F7F1),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) StudioCyanGlow.copy(alpha = 0.42f) else BroadcastRichEmerald.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1.0f)
                            .height(50.dp)
                            .testTag("arabic_dock_speaker_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            StudioAudioRouteCanvasIcon(
                                route = activeAudioRoute,
                                tint = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = activeAudioRoute.arabicLabel,
                                fontFamily = tajawal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else BroadcastDeepEmerald,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3) Host Requests/Moderation Shortcut OR Leave Button
                    if (isPrincipalOrCreator) {
                        Box(modifier = Modifier.height(50.dp)) {
                            Surface(
                                onClick = onOpenModeration,
                                shape = RoundedCornerShape(16.dp),
                                color = if (pendingHandRaiseCount > 0) BroadcastGoldAccent else if (isDark) Color(0xFF152C31) else Color(0xFFF1F5F9),
                                border = BorderStroke(
                                    1.dp,
                                    if (pendingHandRaiseCount > 0) BroadcastGoldLight else StudioCyanGlow.copy(alpha = 0.32f)
                                ),
                                modifier = Modifier
                                    .size(50.dp)
                                    .graphicsLayer {
                                        if (pendingHandRaiseCount > 0) {
                                            scaleX = badgeScale
                                            scaleY = badgeScale
                                        }
                                    }
                                    .testTag("console_moderation_requests_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    StudioShieldCanvasIcon(
                                        tint = if (pendingHandRaiseCount > 0) Color(0xFF1F1604) else if (isDark) BroadcastGoldLight else BroadcastDeepEmerald,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            if (pendingHandRaiseCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = StudioCoralMuted,
                                    border = BorderStroke(1.4.dp, Color.White),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.TopEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$pendingHandRaiseCount",
                                            fontFamily = tajawal,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4) Compact End / Leave Button
                    Surface(
                        onClick = onRequestEndOrLeave,
                        shape = RoundedCornerShape(16.dp),
                        color = BroadcastCoralEnd,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag(if (isPrincipalOrCreator) "arabic_dock_end_btn" else "arabic_dock_leave_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isPrincipalOrCreator) {
                                StudioEndCallCanvasIcon(tint = Color.White, modifier = Modifier.size(20.dp))
                            } else {
                                StudioLeaveDoorCanvasIcon(tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                } else {
                    // LISTENER MODE: STRICTLY ZERO MICROPHONE BUTTON!
                    // 1) Interactive Hand-Raise Button
                    val canTapRaiseHand = !isMutedByAdmin
                    Surface(
                        onClick = { if (canTapRaiseHand) onToggleRaiseHand() },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isMutedByAdmin -> if (isDark) Color(0xFF28181B) else Color(0xFFFEE2E2)
                            hasSelfRaisedHand -> BroadcastGoldAccent
                            else -> BroadcastRichEmerald
                        },
                        border = BorderStroke(
                            1.1.dp,
                            when {
                                isMutedByAdmin -> StudioCoralMuted.copy(alpha = 0.55f)
                                hasSelfRaisedHand -> BroadcastGoldLight
                                else -> StudioCyanGlow.copy(alpha = 0.65f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1.45f)
                            .height(50.dp)
                            .testTag("arabic_dock_raise_hand_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isMutedByAdmin) {
                                StudioMicCanvasIcon(
                                    isMicOn = false,
                                    tint = if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                StudioHandRaiseCanvasIcon(
                                    tint = if (hasSelfRaisedHand) Color(0xFF1F1604) else Color.White,
                                    isRaised = hasSelfRaisedHand,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isMutedByAdmin -> "مكتوم من الإدارة"
                                    hasSelfRaisedHand -> "في انتظار إذن المعلم..."
                                    else -> "ارفع يدك للمداخلة"
                                },
                                fontFamily = tajawal,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    isMutedByAdmin -> if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                                    hasSelfRaisedHand -> Color(0xFF1F1604)
                                    else -> Color.White
                                },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2) Audio Output Route Button for Listeners
                    Surface(
                        onClick = onCycleAudioRoute,
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF103134) else Color(0xFFE6F7F1),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) StudioCyanGlow.copy(alpha = 0.42f) else BroadcastRichEmerald.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("arabic_dock_listener_speaker_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            StudioAudioRouteCanvasIcon(
                                route = activeAudioRoute,
                                tint = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = activeAudioRoute.arabicLabel,
                                fontFamily = tajawal,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else BroadcastDeepEmerald,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3) Leave Broadcast Button
                    Surface(
                        onClick = onRequestEndOrLeave,
                        shape = RoundedCornerShape(16.dp),
                        color = BroadcastCoralEnd,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("arabic_dock_listener_leave_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StudioLeaveDoorCanvasIcon(tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
