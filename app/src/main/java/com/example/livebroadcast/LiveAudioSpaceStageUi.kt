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
import androidx.compose.material3.HorizontalDivider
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
import kotlinx.coroutines.flow.StateFlow

internal enum class AudioEngineConnectionState {
    CONNECTING,
    CONNECTED,
    ERROR
}

/**
 * Clean Glassmorphic Studio Top Bar (`Scaffold.topBar`):
 * - Pulsing LIVE badge, live attendance counter, and signal quality Canvas bars
 * - Broadcast title + role/audience pill (ZERO duplicate End/Leave button — lives cleanly in bottom console)
 * - For Principal/Host: crisp horizontally scrollable action strip with short, never-truncated labels:
 *   "المشاركون والرقابة", "تنبيه عضو", "تخصيص المتحدثين"
 */
@Composable
internal fun SpatialStudioTopBar(
    room: LiveAudioRoom,
    isPrincipalOrCreator: Boolean,
    canSpeakNow: Boolean,
    pendingHandRaiseCount: Int,
    connectionState: AudioEngineConnectionState,
    isDark: Boolean,
    onOpenModeration: () -> Unit,
    onOpenUrgentInvite: () -> Unit,
    onOpenCoHostManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    val glassBg = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xF006151E), Color(0xE00A2322)))
        } else {
            Brush.verticalGradient(listOf(Color(0xF5054738), Color(0xED0A674E)))
        }
    }

    val signalLabel = when (connectionState) {
        AudioEngineConnectionState.CONNECTED -> "متصل بجودة عالية"
        AudioEngineConnectionState.CONNECTING -> "جارٍ تثبيت الصوت..."
        AudioEngineConnectionState.ERROR -> "انقطع الاتصال"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(glassBg)
            .statusBarsPadding()
            .testTag("spatial_studio_top_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Row 1: Pulsing LIVE + Attendance + Signal Quality (fits cleanly on all phone widths)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEF4444).copy(alpha = 0.28f),
                    border = BorderStroke(0.9.dp, Color(0xFFFCA5A5).copy(alpha = 0.80f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PulsingLiveDotCanvas(size = 8.dp)
                        Text(
                            text = "مباشر",
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.26f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StudioGroupCanvasIcon(tint = StudioCyanGlow, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${room.activeParticipants.size.coerceAtLeast(1)} حاضر",
                            fontFamily = tajawal,
                            fontSize = 11.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(
                        0.85.dp,
                        when (connectionState) {
                            AudioEngineConnectionState.CONNECTED -> StudioEmeraldNeon.copy(alpha = 0.68f)
                            AudioEngineConnectionState.CONNECTING -> StudioGoldGlow.copy(alpha = 0.68f)
                            AudioEngineConnectionState.ERROR -> StudioCoralMuted.copy(alpha = 0.80f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StudioSignalQualityCanvas(
                            connectionState = connectionState,
                            modifier = Modifier.size(width = 16.dp, height = 11.dp)
                        )
                        Text(
                            text = signalLabel,
                            fontFamily = tajawal,
                            fontSize = 10.5.sp,
                            color = Color.White.copy(alpha = 0.95f),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Row 2: Broadcast title + Role / Audience badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = room.title,
                    fontFamily = tajawal,
                    fontSize = 16.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = StudioGoldGlow.copy(alpha = 0.22f),
                    border = BorderStroke(0.85.dp, StudioGoldGlow.copy(alpha = 0.60f))
                ) {
                    Text(
                        text = when {
                            isPrincipalOrCreator -> "مشرف البث"
                            canSpeakNow -> "متحدث على المنصة"
                            else -> room.audienceDisplayLabel
                        },
                        fontFamily = tajawal,
                        fontSize = 10.5.sp,
                        color = BroadcastGoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Row 3: Principal / Host Studio Control Strip (short, crisp labels — zero truncation!)
        if (isPrincipalOrCreator) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1) المشاركون والرقابة
                Surface(
                    onClick = onOpenModeration,
                    shape = RoundedCornerShape(12.dp),
                    color = if (pendingHandRaiseCount > 0) BroadcastGoldAccent.copy(alpha = 0.34f)
                    else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        if (pendingHandRaiseCount > 0) 1.1.dp else 0.85.dp,
                        BroadcastGoldLight.copy(alpha = if (pendingHandRaiseCount > 0) 0.95f else 0.55f)
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("room_participants_moderation_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioShieldCanvasIcon(tint = BroadcastGoldLight, modifier = Modifier.size(15.dp))
                        Text(
                            text = "المشاركون والرقابة",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                        if (pendingHandRaiseCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = StudioCoralMuted
                            ) {
                                Text(
                                    text = "$pendingHandRaiseCount",
                                    fontFamily = tajawal,
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // 2) تنبيه عضو
                Surface(
                    onClick = onOpenUrgentInvite,
                    shape = RoundedCornerShape(12.dp),
                    color = BroadcastGoldAccent.copy(alpha = 0.24f),
                    border = BorderStroke(0.85.dp, BroadcastGoldLight.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("room_urgent_invite_member_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioBellCanvasIcon(tint = BroadcastGoldLight, modifier = Modifier.size(15.dp))
                        Text(
                            text = "تنبيه عضو",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false
                        )
                    }
                }

                // 3) تخصيص المتحدثين
                Surface(
                    onClick = onOpenCoHostManager,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.34f)),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("room_delegate_cohost_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioAddSpeakerCanvasIcon(tint = BroadcastMintSoft, modifier = Modifier.size(15.dp))
                        Text(
                            text = "تخصيص المتحدثين",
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
            color = StudioCyanGlow.copy(alpha = if (isDark) 0.24f else 0.32f)
        )
    }
}

/**
 * Zero-Overlap Scrollable Studio Stage (`LazyColumn` inside `Scaffold` using exact `contentPadding`):
 * - Accepts `StateFlow<Float>` audio streams (NOT raw `Float`) so speaking NEVER triggers
 *   recomposition of this list, its items, or the hidden WebView!
 * - Renders: Admin-Mute Banner, Promoted Welcome Banner, Connection Error / Mic Permission Cards,
 *   Elevated Host Pedestal, Live Sculpted Equalizer Card, Promoted Speakers Stage, Hand-Raise Queue,
 *   and Listeners Gallery ("المستمعون في القاعة") cleanly above the bottom dock.
 */
@Composable
internal fun LiveAudioSpaceStageBody(
    room: LiveAudioRoom,
    currentUserId: String,
    schoolConfig: SchoolConfig,
    isPrincipalOrCreator: Boolean,
    isMutedByAdmin: Boolean,
    canSpeakNow: Boolean,
    hasAudioPermission: Boolean,
    permissionDeniedOnce: Boolean,
    isLocalMicOn: Boolean,
    isLocalSpeaking: Boolean,
    isRemoteAudioActive: Boolean,
    localAudioLevelFlow: StateFlow<Float>,
    remoteAudioLevelFlow: StateFlow<Float>,
    connectionState: AudioEngineConnectionState,
    connectionErrorText: String?,
    showPromotionBanner: Boolean,
    contentPadding: PaddingValues,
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

    val isSelfActivelyTransmitting = canSpeakNow && hasAudioPermission && isLocalMicOn && isLocalSpeaking

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("live_space_stage_lazy_column"),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0) Admin-Mute Lock Banner
        if (isMutedByAdmin) {
            item(key = "admin_muted_lock_banner_item") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BroadcastCoralEnd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_muted_lock_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioMicCanvasIcon(
                            isMicOn = false,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "تم كتم صوتك وإعادتك لوضع المستمع من قِبل الإدارة حتى إلغاء الكتم.",
                            fontFamily = tajawal,
                            fontSize = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 1) Promoted Student Welcome Banner
        if (showPromotionBanner) {
            item(key = "promoted_welcome_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) Color(0xD9064E3B) else Color(0xFF047857),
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
                            SculptedMicCanvasIcon(
                                isMicOn = true,
                                audioLevelFlow = localAudioLevelFlow,
                                modifier = Modifier.size(22.dp)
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

        // 2) Connection Error / Mic Permission Cards (only when needed)
        if (connectionState == AudioEngineConnectionState.ERROR) {
            item(key = "connection_error_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color(0xCC3B1116) else Color(0xFFFEE2E2),
                    border = BorderStroke(1.dp, StudioCoralMuted.copy(alpha = 0.72f)),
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
                        SculptedMicCanvasIcon(isMicOn = false, modifier = Modifier.size(26.dp))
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

        // 3) Elevated Host / Principal Pedestal
        if (hostParticipant != null) {
            item(key = "elevated_host_pedestal") {
                val isSelfHost = hostParticipant.userId == currentUserId
                val hostMicOn = if (isSelfHost) (canSpeakNow && hasAudioPermission && isLocalMicOn) else hostParticipant.isMicOn
                val hostAudioFlow = if (isSelfHost) localAudioLevelFlow else remoteAudioLevelFlow
                val hostSpeaking = if (isSelfHost) {
                    hostMicOn && isLocalSpeaking
                } else {
                    hostMicOn && (hostParticipant.isSpeaking || isRemoteAudioActive)
                }

                ElevatedHostPedestalCard(
                    participant = hostParticipant,
                    isSelf = isSelfHost,
                    isMicOn = hostMicOn,
                    isSpeaking = hostSpeaking,
                    audioLevelFlow = hostAudioFlow,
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

        // 4) Rich Sculpted Studio Equalizer Card (Deep Emerald-Indigo, zero parent recomposition)
        item(key = "central_studio_equalizer") {
            LiveSculptedEqualizerCard(
                localAudioLevelFlow = localAudioLevelFlow,
                remoteAudioLevelFlow = remoteAudioLevelFlow,
                isLocalSpeaking = isLocalSpeaking,
                isRemoteAudioActive = isRemoteAudioActive,
                isSelfTransmitting = isSelfActivelyTransmitting,
                connectionState = connectionState
            )
        }

        // 5) Promoted Speakers Stage (Approved Hand-Raisers)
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
                        SculptedMicCanvasIcon(isMicOn = true, modifier = Modifier.size(20.dp))
                        Text(
                            text = "المتحدثون على المنصة (${promotedSpeakers.size})",
                            fontFamily = tajawal,
                            fontSize = 13.5.sp,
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
                            val spkAudioFlow = if (isSelf) localAudioLevelFlow else remoteAudioLevelFlow
                            val spkSpeaking = if (isSelf) {
                                spkMicOn && isLocalSpeaking
                            } else {
                                spkMicOn && (speaker.isSpeaking || isRemoteAudioActive)
                            }
                            PromotedSpeakerPedestalTile(
                                participant = speaker,
                                isSelf = isSelf,
                                isMicOn = spkMicOn,
                                isSpeaking = spkSpeaking,
                                audioLevelFlow = spkAudioFlow,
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
                            SculptedHandRaiseCanvasIcon(
                                isRaised = true,
                                modifier = Modifier.size(22.dp)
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
                                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFFEE2E2),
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

        // 7) Listeners Section ("المستمعون في القاعة") — Always cleanly visible above bottom bar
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
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) Color.White else BroadcastDeepEmerald
                    )
                }
                Text(
                    text = if (isPrincipalOrCreator) "اضغط للتحكّم" else "وضع الاستماع المباشر",
                    fontFamily = tajawal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color.White.copy(alpha = 0.68f) else BroadcastDeepEmerald.copy(alpha = 0.68f)
                )
            }
        }

        if (listeners.isEmpty()) {
            item(key = "listeners_empty_state") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.85f),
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
                        color = if (isDark) Color.White.copy(alpha = 0.74f) else BroadcastDeepEmerald.copy(alpha = 0.74f),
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

/**
 * Elevated Teacher/Host Pedestal with subtle perspective tilt, sculpted golden crown,
 * and zero-recomposition StateFlow acoustic spectrum ring + mini live waveform.
 */
@Composable
private fun ElevatedHostPedestalCard(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    isMicOn: Boolean,
    isSpeaking: Boolean,
    audioLevelFlow: StateFlow<Float>,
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
                    rotationX = 3.5f
                    shadowElevation = if (isDark) 16f else 12f
                }
                .clip(RoundedCornerShape(26.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(Color(0xEB0B2926), Color(0xF0071A21))
                        } else {
                            listOf(Color(0xF8FFFFFF), Color(0xF2E6F7F1))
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
                // Sculpted Golden Crown Host Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BroadcastGoldAccent.copy(alpha = if (isDark) 0.24f else 0.16f),
                    border = BorderStroke(0.9.dp, StudioGoldGlow.copy(alpha = 0.78f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SculptedCrownCanvasIcon(modifier = Modifier.size(18.dp))
                        Text(
                            text = "منصة مشرف البث",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) BroadcastGoldLight else Color(0xFF92400E)
                        )
                    }
                }

                // Avatar + Multi-layered Acoustic Halo + Sculpted Mic Status Chip
                Box(
                    modifier = Modifier.size(106.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SpeakerLiveSpectrumRingCanvas(
                        audioLevelFlow = audioLevelFlow,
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

                    Surface(
                        shape = CircleShape,
                        color = if (isMicOn) StudioEmeraldNeon else StudioCoralMuted,
                        border = BorderStroke(2.dp, if (isDark) Color(0xFF071A21) else Color.White),
                        modifier = Modifier
                            .size(29.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StudioMicCanvasIcon(
                                isMicOn = isMicOn,
                                tint = Color.White,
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

                // Live mini waveform + status label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniSpeakerWaveformCanvas(
                        audioLevelFlow = audioLevelFlow,
                        isActive = isMicOn && isSpeaking,
                        accentColor = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                        modifier = Modifier.size(width = 50.dp, height = 16.dp)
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
 * Promoted Speaker Pedestal Tile (Approved Hand-Raisers) reading audioLevelFlow strictly in leaf Canvas.
 */
@Composable
private fun PromotedSpeakerPedestalTile(
    participant: LiveRoomParticipant,
    isSelf: Boolean,
    isMicOn: Boolean,
    isSpeaking: Boolean,
    audioLevelFlow: StateFlow<Float>,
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
        color = if (isDark) Color(0xCC0C2825) else Color(0xF5FFFFFF),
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
                    audioLevelFlow = audioLevelFlow,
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
                audioLevelFlow = audioLevelFlow,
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
            isDark -> Color(0xA60B1F22)
            else -> Color(0xEBFFFFFF)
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
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StudioHandRaiseCanvasIcon(
                                tint = Color(0xFF1F1604),
                                isRaised = true,
                                modifier = Modifier.size(13.dp)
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
 * Structured Zero-Overlap Bottom Dock (`Scaffold.bottomBar` with `navigationBarsPadding()`):
 * - Top integrated strip: "تفاعل صامت" with 3 glossy sculpted glass-bead reaction spheres
 * - Bottom row: Equal-width (`Modifier.weight(1f)`) sculpted studio tiles, each featuring
 *   a prominent sculpted animated Canvas icon on top + ONE single short Arabic label underneath (no "..."):
 *   - Host/Principal (4 equal tiles): الميكروفون | مكبّر/سماعة/بلوتوث | الرقابة | إنهاء
 *   - Co-Host Speaker (3 equal tiles): الميكروفون | مكبّر/سماعة/بلوتوث | مغادرة
 *   - Listener (ZERO mic button! 3 equal tiles): رفع اليد | مكبّر/سماعة/بلوتوث | مغادرة
 */
@Composable
internal fun StructuredStudioBottomDock(
    canSpeakNow: Boolean,
    isPrincipalOrCreator: Boolean,
    isMutedByAdmin: Boolean,
    hasAudioPermission: Boolean,
    isLocalMicOn: Boolean,
    localAudioLevelFlow: StateFlow<Float>,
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

    val infinite = rememberInfiniteTransition(label = "dock_badge_pulse")
    val badgeScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dock_badge_scale"
    )

    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = if (isDark) Color(0xF507161E) else Color(0xFAFFFFFF),
        border = BorderStroke(
            width = 1.1.dp,
            brush = Brush.horizontalGradient(
                colors = if (isDark) {
                    listOf(
                        StudioCyanGlow.copy(alpha = 0.36f),
                        StudioGoldGlow.copy(alpha = 0.34f),
                        StudioEmeraldNeon.copy(alpha = 0.36f)
                    )
                } else {
                    listOf(
                        BroadcastRichEmerald.copy(alpha = 0.22f),
                        BroadcastGoldAccent.copy(alpha = 0.30f),
                        BroadcastRichEmerald.copy(alpha = 0.22f)
                    )
                }
            )
        ),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_audio_arabic_bottom_dock")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Top Integrated Silent Reactions Strip (3 glossy sculpted glass-bead spheres)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "تفاعل صامت",
                    fontFamily = tajawal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White.copy(alpha = 0.72f) else BroadcastDeepEmerald.copy(alpha = 0.74f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioReactionType.entries.forEach { reactionType ->
                        SculptedReactionOrbButton(
                            type = reactionType,
                            onClick = { onSendReaction(reactionType) }
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = if (isDark) Color.White.copy(alpha = 0.09f) else BroadcastRichEmerald.copy(alpha = 0.12f)
            )

            // Bottom Equal-Width Sculpted Console Tiles (Icon Top + 1 Crisp Word Bottom — Zero "...")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canSpeakNow) {
                    val micActive = hasAudioPermission && isLocalMicOn

                    // 1) Microphone Tile
                    SculptedDockTile(
                        label = when {
                            !hasAudioPermission -> "تفعيل"
                            micActive -> "الميكروفون"
                            else -> "مكتوم"
                        },
                        containerBrush = when {
                            !hasAudioPermission -> Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309)))
                            micActive -> Brush.verticalGradient(listOf(Color(0xFF0E7A5F), Color(0xFF064E3B)))
                            else -> Brush.verticalGradient(listOf(Color(0xFFBE123C), Color(0xFF881337)))
                        },
                        borderColor = when {
                            !hasAudioPermission -> BroadcastGoldLight.copy(alpha = 0.85f)
                            micActive -> StudioCyanGlow.copy(alpha = 0.75f)
                            else -> Color(0xFFFDA4AF).copy(alpha = 0.72f)
                        },
                        labelColor = Color.White,
                        onClick = onToggleMic,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("arabic_dock_mic_toggle_btn")
                    ) {
                        SculptedMicCanvasIcon(
                            isMicOn = micActive,
                            audioLevelFlow = localAudioLevelFlow,
                            modifier = Modifier.size(27.dp)
                        )
                    }

                    // 2) Audio Route Tile (مكبّر / سماعة / بلوتوث)
                    SculptedDockTile(
                        label = activeAudioRoute.shortConsoleLabel,
                        containerBrush = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF10333B), Color(0xFF0A2029)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFEAF7F3), Color(0xFFD5EFE7)))
                        },
                        borderColor = if (isDark) StudioCyanGlow.copy(alpha = 0.45f) else BroadcastRichEmerald.copy(alpha = 0.35f),
                        labelColor = if (isDark) Color.White else BroadcastDeepEmerald,
                        onClick = onCycleAudioRoute,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("arabic_dock_speaker_toggle_btn")
                    ) {
                        SculptedAudioRouteCanvasIcon(
                            route = activeAudioRoute,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // 3) Moderation Tile (Principal / Host only, with pulsing count badge)
                    if (isPrincipalOrCreator) {
                        Box(modifier = Modifier.weight(1f)) {
                            SculptedDockTile(
                                label = "الرقابة",
                                containerBrush = if (pendingHandRaiseCount > 0) {
                                    Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E)))
                                } else if (isDark) {
                                    Brush.verticalGradient(listOf(Color(0xFF142E33), Color(0xFF0B1E24)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFFFEF7E4), Color(0xFFFDECC8)))
                                },
                                borderColor = if (pendingHandRaiseCount > 0) {
                                    BroadcastGoldLight
                                } else {
                                    StudioGoldGlow.copy(alpha = 0.50f)
                                },
                                labelColor = if (pendingHandRaiseCount > 0 || isDark) Color.White else Color(0xFF78350F),
                                onClick = onOpenModeration,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (pendingHandRaiseCount > 0) {
                                            scaleX = badgeScale
                                            scaleY = badgeScale
                                        }
                                    }
                                    .testTag("console_moderation_requests_btn")
                            ) {
                                SculptedShieldCanvasIcon(modifier = Modifier.size(26.dp))
                            }

                            if (pendingHandRaiseCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = StudioCoralMuted,
                                    border = BorderStroke(1.5.dp, Color.White),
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

                    // 4) End Broadcast / Leave Tile (Sculpted Crimson)
                    SculptedDockTile(
                        label = if (isPrincipalOrCreator) "إنهاء" else "مغادرة",
                        containerBrush = Brush.verticalGradient(listOf(Color(0xFFE11D48), Color(0xFF9F1239))),
                        borderColor = Color(0xFFFDA4AF).copy(alpha = 0.72f),
                        labelColor = Color.White,
                        onClick = onRequestEndOrLeave,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(if (isPrincipalOrCreator) "arabic_dock_end_btn" else "arabic_dock_leave_btn")
                    ) {
                        SculptedEndOrLeaveCanvasIcon(
                            isEndBroadcast = isPrincipalOrCreator,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                } else {
                    // LISTENER MODE: STRICTLY ZERO MICROPHONE BUTTON! (3 equal-width tiles)
                    val canTapRaiseHand = !isMutedByAdmin

                    // 1) Hand Raise Tile
                    SculptedDockTile(
                        label = when {
                            isMutedByAdmin -> "مكتوم"
                            hasSelfRaisedHand -> "بانتظار الإذن"
                            else -> "رفع اليد"
                        },
                        containerBrush = when {
                            isMutedByAdmin -> Brush.verticalGradient(listOf(Color(0xFF4C1D24), Color(0xFF2D1014)))
                            hasSelfRaisedHand -> Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E)))
                            else -> Brush.verticalGradient(listOf(Color(0xFF0E7A5F), Color(0xFF064E3B)))
                        },
                        borderColor = when {
                            isMutedByAdmin -> StudioCoralMuted.copy(alpha = 0.55f)
                            hasSelfRaisedHand -> BroadcastGoldLight
                            else -> StudioCyanGlow.copy(alpha = 0.68f)
                        },
                        labelColor = Color.White,
                        onClick = { if (canTapRaiseHand) onToggleRaiseHand() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("arabic_dock_raise_hand_btn")
                    ) {
                        if (isMutedByAdmin) {
                            SculptedMicCanvasIcon(isMicOn = false, modifier = Modifier.size(25.dp))
                        } else {
                            SculptedHandRaiseCanvasIcon(
                                isRaised = hasSelfRaisedHand,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }

                    // 2) Audio Route Tile for Listeners
                    SculptedDockTile(
                        label = activeAudioRoute.shortConsoleLabel,
                        containerBrush = if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF10333B), Color(0xFF0A2029)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFFEAF7F3), Color(0xFFD5EFE7)))
                        },
                        borderColor = if (isDark) StudioCyanGlow.copy(alpha = 0.45f) else BroadcastRichEmerald.copy(alpha = 0.35f),
                        labelColor = if (isDark) Color.White else BroadcastDeepEmerald,
                        onClick = onCycleAudioRoute,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("arabic_dock_listener_speaker_btn")
                    ) {
                        SculptedAudioRouteCanvasIcon(
                            route = activeAudioRoute,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // 3) Leave Broadcast Tile
                    SculptedDockTile(
                        label = "مغادرة",
                        containerBrush = Brush.verticalGradient(listOf(Color(0xFFE11D48), Color(0xFF9F1239))),
                        borderColor = Color(0xFFFDA4AF).copy(alpha = 0.72f),
                        labelColor = Color.White,
                        onClick = onRequestEndOrLeave,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("arabic_dock_listener_leave_btn")
                    ) {
                        SculptedEndOrLeaveCanvasIcon(
                            isEndBroadcast = false,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SculptedDockTile(
    label: String,
    containerBrush: Brush,
    borderColor: Color,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val tajawal = ArabicFontLoader.cachedFontFamily
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(17.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = modifier.height(62.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBrush)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
        ) {
            iconContent()
            Text(
                text = label,
                fontFamily = tajawal,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = labelColor,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
    }
}
