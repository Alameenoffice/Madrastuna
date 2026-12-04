package com.example.livebroadcast

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SchoolConfig
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.DailyStatusBadgeSpec
import com.example.ui.components.SmartWelcomeProfileAvatar
import com.example.ui.components.resolveSmartAvatarPersona
import com.example.ui.theme.ArabicFontLoader

/**
 * Spatial Studio Moderation Sheet for the Principal / Broadcast Host.
 * Provides 1-tap Approve/Decline for Hand-Raise requests, 1-tap Grant/Demote Speaker,
 * Mute/Unmute, Kick, Ban, and Unban — built with pure Compose Canvas icons and Tajawal font.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomParticipantsModerationSheet(
    room: LiveAudioRoom,
    currentUserId: String,
    allAccounts: List<UserAccount>,
    schoolConfig: SchoolConfig,
    onGrantSpeak: (LiveRoomParticipant) -> Unit,
    onRevokeSpeak: (LiveRoomParticipant) -> Unit,
    onDeclineSpeakRequest: (LiveRoomParticipant) -> Unit,
    onToggleMute: (LiveRoomParticipant) -> Unit,
    onKick: (LiveRoomParticipant) -> Unit,
    onBan: (LiveRoomParticipant) -> Unit,
    onUnban: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val tajawal = ArabicFontLoader.cachedFontFamily

    var selectedTab by remember { mutableIntStateOf(0) }
    var confirmKickTarget by remember { mutableStateOf<LiveRoomParticipant?>(null) }
    var confirmBanTarget by remember { mutableStateOf<LiveRoomParticipant?>(null) }

    val sortedParticipants = remember(
        room.activeParticipants,
        room.hostId,
        room.coHosts,
        room.handRaisedUserIds,
        room.mutedUserIds
    ) {
        room.activeParticipants.values.sortedWith(
            compareByDescending<LiveRoomParticipant> { it.userId == room.hostId }
                .thenByDescending { room.hasRaisedHand(it.userId) }
                .thenByDescending { room.canParticipantSpeak(it.userId, it.role) }
                .thenBy { it.fullName }
        )
    }

    val pendingRequestsCount = remember(sortedParticipants, room.handRaisedUserIds) {
        sortedParticipants.count { room.hasRaisedHand(it.userId) }
    }

    val bannedEntries = remember(room.bannedUserIds, room.bannedUsersInfo, allAccounts) {
        room.bannedUserIds.map { uid ->
            val resolvedName = room.bannedUsersInfo[uid]?.takeIf { it.isNotBlank() }
                ?: allAccounts.firstOrNull { it.id == uid }?.fullName?.takeIf { it.isNotBlank() }
                ?: "مستخدم محظور"
            uid to resolvedName
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("room_participants_moderation_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(StudioEmeraldNeon.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StudioShieldCanvasIcon(
                            tint = if (isDark) StudioCyanGlow else BroadcastRichEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "إدارة المشاركين وطلبات المداخلة",
                            fontFamily = tajawal,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = if (pendingRequestsCount > 0) {
                                "$pendingRequestsCount طلب مداخلة بانتظار موافقتك • ${sortedParticipants.size} حاضر"
                            } else {
                                "منح الميكروفون، الإعادة لمستمع، الكتم، والرقابة الفورية"
                            },
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    StudioCloseCanvasIcon(
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Two-tab segmented selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { selectedTab = 0 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedTab == 0) BroadcastRichEmerald else colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(
                        1.dp,
                        if (selectedTab == 0) StudioCyanGlow.copy(alpha = 0.6f) else colorScheme.outline.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("moderation_tab_active")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        StudioGroupCanvasIcon(
                            tint = if (selectedTab == 0) Color.White else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "الحاضرون (${sortedParticipants.size})",
                            fontFamily = tajawal,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedTab == 0) Color.White else colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    onClick = { selectedTab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedTab == 1) BroadcastCoralEnd else colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(
                        1.dp,
                        if (selectedTab == 1) BroadcastCoralEnd else colorScheme.outline.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("moderation_tab_banned")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        StudioBlockCanvasIcon(
                            tint = if (selectedTab == 1) Color.White else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "المحظورون (${bannedEntries.size})",
                            fontFamily = tajawal,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedTab == 1) Color.White else colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                if (sortedParticipants.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا يوجد مشاركون متصلون حالياً غيرك في هذه الغرفة.",
                            fontFamily = tajawal,
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(sortedParticipants, key = { it.userId }) { participant ->
                            val isHostRow = participant.userId == room.hostId
                            val isSelfRow = participant.userId == currentUserId
                            val isMuted = room.isUserMuted(participant.userId)
                            val hasRaisedHand = room.hasRaisedHand(participant.userId)
                            val isAuthorizedSpeaker = !isMuted && room.canParticipantSpeak(participant.userId, participant.role)
                            val canModerateRow = !isHostRow && !isSelfRow &&
                                !participant.role.equals(UserRole.ADMIN.name, ignoreCase = true)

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
                            val badge = remember(isHostRow, isMuted, hasRaisedHand, isAuthorizedSpeaker) {
                                DailyStatusBadgeSpec(
                                    label = roleEnum.arabicTitle,
                                    ringColors = when {
                                        isHostRow -> listOf(BroadcastGoldAccent, BroadcastGoldLight)
                                        hasRaisedHand -> listOf(BroadcastGoldAccent, StudioGoldGlow)
                                        isMuted -> listOf(BroadcastCoralEnd, Color(0xFFFCA5A5))
                                        isAuthorizedSpeaker -> listOf(StudioCyanGlow, StudioEmeraldNeon)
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
                                    hasRaisedHand -> if (isDark) Color(0xFF28200D) else Color(0xFFFFFBEB)
                                    isMuted -> if (isDark) Color(0xFF2B1317) else Color(0xFFFEF2F2)
                                    isAuthorizedSpeaker -> if (isDark) Color(0xFF0E2927) else Color(0xFFECFDF5)
                                    isDark -> Color.White.copy(alpha = 0.05f)
                                    else -> Color(0xFFF8FAFC)
                                },
                                border = BorderStroke(
                                    width = if (hasRaisedHand) 1.2.dp else 0.85.dp,
                                    color = when {
                                        hasRaisedHand -> StudioGoldGlow.copy(alpha = 0.85f)
                                        isMuted -> StudioCoralMuted.copy(alpha = 0.50f)
                                        isAuthorizedSpeaker -> StudioEmeraldNeon.copy(alpha = 0.45f)
                                        else -> colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("moderation_participant_row_${participant.userId}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SmartWelcomeProfileAvatar(
                                            photoSource = participant.avatarUrl,
                                            contentDescription = participant.fullName,
                                            persona = persona,
                                            statusBadge = badge,
                                            onClick = {},
                                            avatarSize = 42.dp,
                                            showStatusBadge = false
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isSelfRow) "${participant.fullName} (أنت)" else participant.fullName,
                                                    fontFamily = tajawal,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (hasRaisedHand) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = BroadcastGoldAccent
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            StudioHandRaiseCanvasIcon(
                                                                tint = Color(0xFF1F1604),
                                                                isRaised = true,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                            Text(
                                                                text = "يطلب التحدث",
                                                                fontFamily = tajawal,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color(0xFF1F1604)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Text(
                                                text = buildString {
                                                    append(roleEnum.arabicTitle)
                                                    when {
                                                        isHostRow -> append(" • مشرف البث")
                                                        isMuted -> append(" • مكتوم")
                                                        isAuthorizedSpeaker -> append(" • متحدث على المنصة")
                                                        else -> append(" • مستمع")
                                                    }
                                                },
                                                fontFamily = tajawal,
                                                fontSize = 11.sp,
                                                color = if (isMuted) {
                                                    if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                                                } else if (isAuthorizedSpeaker) {
                                                    if (isDark) StudioCyanGlow else BroadcastRichEmerald
                                                } else {
                                                    colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (canModerateRow) {
                                        // 1-Tap Approve / Decline bar for Hand-Raisers
                                        if (hasRaisedHand && !isAuthorizedSpeaker && !isMuted) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    onClick = { onGrantSpeak(participant) },
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = BroadcastRichEmerald,
                                                    modifier = Modifier
                                                        .weight(1.3f)
                                                        .height(36.dp)
                                                        .testTag("mod_accept_hand_raise_${participant.userId}")
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        StudioCheckCanvasIcon(tint = Color.White, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = "السماح بالتحدث الآن",
                                                            fontFamily = tajawal,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    onClick = { onDeclineSpeakRequest(participant) },
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = StudioCoralMuted.copy(alpha = 0.16f),
                                                    border = BorderStroke(0.9.dp, StudioCoralMuted.copy(alpha = 0.45f)),
                                                    modifier = Modifier
                                                        .weight(0.7f)
                                                        .height(36.dp)
                                                        .testTag("mod_decline_hand_raise_${participant.userId}")
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        StudioCloseCanvasIcon(
                                                            tint = if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "رفض",
                                                            fontFamily = tajawal,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Direct 1-tap moderation actions row: Promote/Demote, Mute/Unmute, Kick, Ban
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Promote / Demote to Listener
                                            Surface(
                                                onClick = {
                                                    if (isAuthorizedSpeaker) onRevokeSpeak(participant)
                                                    else onGrantSpeak(participant)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isAuthorizedSpeaker) {
                                                    BroadcastGoldAccent.copy(alpha = if (isDark) 0.25f else 0.16f)
                                                } else {
                                                    StudioEmeraldNeon.copy(alpha = if (isDark) 0.22f else 0.14f)
                                                },
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (isAuthorizedSpeaker) BroadcastGoldAccent.copy(alpha = 0.6f)
                                                    else StudioEmeraldNeon.copy(alpha = 0.5f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1.25f)
                                                    .height(34.dp)
                                                    .testTag("mod_toggle_speak_${participant.userId}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    StudioMicCanvasIcon(
                                                        isMicOn = !isAuthorizedSpeaker,
                                                        tint = if (isAuthorizedSpeaker) {
                                                            if (isDark) BroadcastGoldLight else Color(0xFF92400E)
                                                        } else {
                                                            if (isDark) StudioCyanGlow else BroadcastRichEmerald
                                                        },
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isAuthorizedSpeaker) "إعادة لمستمع" else "منح التحدث",
                                                        fontFamily = tajawal,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isAuthorizedSpeaker) {
                                                            if (isDark) BroadcastGoldLight else Color(0xFF92400E)
                                                        } else {
                                                            if (isDark) StudioCyanGlow else BroadcastRichEmerald
                                                        },
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }

                                            // Mute / Unmute
                                            Surface(
                                                onClick = { onToggleMute(participant) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isMuted) BroadcastRichEmerald.copy(alpha = 0.18f)
                                                else StudioCoralMuted.copy(alpha = 0.14f),
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (isMuted) BroadcastRichEmerald.copy(alpha = 0.5f)
                                                    else StudioCoralMuted.copy(alpha = 0.45f)
                                                ),
                                                modifier = Modifier
                                                    .weight(0.95f)
                                                    .height(34.dp)
                                                    .testTag("mod_mute_${participant.userId}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    StudioMicCanvasIcon(
                                                        isMicOn = isMuted,
                                                        tint = if (isMuted) {
                                                            if (isDark) BroadcastMintSoft else BroadcastRichEmerald
                                                        } else {
                                                            if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                                                        },
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = if (isMuted) "فك الكتم" else "كتم",
                                                        fontFamily = tajawal,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isMuted) {
                                                            if (isDark) BroadcastMintSoft else BroadcastRichEmerald
                                                        } else {
                                                            if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted
                                                        },
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }

                                            // Kick
                                            Surface(
                                                onClick = { confirmKickTarget = participant },
                                                shape = RoundedCornerShape(10.dp),
                                                color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("mod_kick_${participant.userId}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    StudioKickUserCanvasIcon(
                                                        tint = colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }

                                            // Ban
                                            Surface(
                                                onClick = { confirmBanTarget = participant },
                                                shape = RoundedCornerShape(10.dp),
                                                color = StudioCoralMuted.copy(alpha = 0.20f),
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("mod_ban_${participant.userId}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    StudioBlockCanvasIcon(
                                                        tint = if (isDark) Color(0xFFFCA5A5) else StudioCoralMuted,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Banned Users List
                if (bannedEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا يوجد أي مستخدم محظور في هذا البث حالياً.",
                            fontFamily = tajawal,
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(bannedEntries, key = { "banned_${it.first}" }) { (uid, name) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) colorScheme.surfaceVariant.copy(alpha = 0.45f) else Color(0xFFFEF2F2),
                                border = BorderStroke(0.9.dp, BroadcastCoralEnd.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = BroadcastCoralEnd.copy(alpha = 0.18f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                StudioBlockCanvasIcon(
                                                    tint = if (isDark) Color(0xFFFCA5A5) else BroadcastCoralEnd,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = name,
                                                fontFamily = tajawal,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = "محظور من دخول هذا البث",
                                                fontFamily = tajawal,
                                                fontSize = 11.sp,
                                                color = if (isDark) Color(0xFFFCA5A5) else BroadcastCoralEnd
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { onUnban(uid, name) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = BroadcastRichEmerald,
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("mod_unban_$uid")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            StudioUnlockCanvasIcon(tint = Color.White, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = "فك الحظر",
                                                fontFamily = tajawal,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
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

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    // Confirm Kick
    confirmKickTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmKickTarget = null },
            title = { Text("تأكيد الطرد من البث", fontFamily = tajawal, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "هل تريد إخراج «${target.fullName}» من هذه الجلسة الآن؟ سيُسمح له بالانضمام إلى البثوث اللاحقة.",
                    fontFamily = tajawal,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = target
                        confirmKickTarget = null
                        onKick(p)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("إخراج من البث", fontFamily = tajawal, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmKickTarget = null }) {
                    Text("إلغاء", fontFamily = tajawal)
                }
            }
        )
    }

    // Confirm Ban
    confirmBanTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmBanTarget = null },
            title = { Text("تأكيد حظر المشارك من هذا البث", fontFamily = tajawal, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "سيتم إخراج «${target.fullName}» فوراً ومنعه من إعادة الدخول لهذا البث ما لم تقم بفك الحظر عنه.",
                    fontFamily = tajawal,
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = target
                        confirmBanTarget = null
                        onBan(p)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCoralEnd),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("حظر من البث", fontFamily = tajawal, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBanTarget = null }) {
                    Text("إلغاء", fontFamily = tajawal)
                }
            }
        )
    }
}

/**
 * Searchable Multi-Select Sheet allowing the Principal to send an Urgent Join Invite
 * ("تنبيه عضو للدخول") to eligible school members who are not currently inside the broadcast.
 * Pure Compose Canvas icons + Tajawal font.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrgentMemberInviteSheet(
    eligibleAbsentUsers: List<UserAccount>,
    schoolConfig: SchoolConfig,
    isSending: Boolean,
    onSendInvites: (List<UserAccount>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val tajawal = ArabicFontLoader.cachedFontFamily
    var searchQuery by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filteredUsers = remember(eligibleAbsentUsers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) eligibleAbsentUsers
        else eligibleAbsentUsers.filter { u ->
            u.fullName.contains(q, ignoreCase = true) ||
                u.role.arabicTitle.contains(q, ignoreCase = true) ||
                u.specialty.contains(q, ignoreCase = true) ||
                u.gradeClass.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("urgent_member_invite_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BroadcastGoldAccent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StudioBellCanvasIcon(tint = BroadcastGoldAccent, modifier = Modifier.size(19.dp))
                    }
                    Column {
                        Text(
                            text = "تنبيه عضو للدخول العاجل",
                            fontFamily = tajawal,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "اختر الأعضاء غير الموجودين حالياً لإرسال تنبيه فوري بالانضمام",
                            fontFamily = tajawal,
                            fontSize = 11.5.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    StudioCloseCanvasIcon(tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث بالاسم أو الصفة أو الصف...", fontFamily = tajawal) },
                leadingIcon = {
                    StudioSearchCanvasIcon(tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            StudioCloseCanvasIcon(tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("urgent_invite_search_input")
            )

            if (filteredUsers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (eligibleAbsentUsers.isEmpty()) {
                            "جميع الأعضاء المؤهلين موجودون حالياً داخل غرفة البث."
                        } else {
                            "لا توجد نتائج مطابقة للبحث."
                        },
                        fontFamily = tajawal,
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredUsers, key = { "invite_cand_${it.id}" }) { user ->
                        val isChosen = user.id in selectedIds
                        val persona = remember(user.id, user.gender, user.fullName) {
                            resolveSmartAvatarPersona(
                                role = user.role,
                                gender = user.gender,
                                schoolGenderType = schoolConfig.schoolGenderType,
                                fullName = user.fullName
                            )
                        }
                        val badge = remember(isChosen) {
                            DailyStatusBadgeSpec(
                                label = user.role.arabicTitle,
                                ringColors = if (isChosen) listOf(BroadcastGoldAccent, BroadcastRichEmerald)
                                else listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0)),
                                pillBackground = BroadcastDeepEmerald,
                                pillBorder = Color.White,
                                pillTextColor = Color.White
                            )
                        }

                        Surface(
                            onClick = {
                                if (isChosen) selectedIds.remove(user.id)
                                else selectedIds.add(user.id)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isChosen) colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (isChosen) 1.2.dp else 0.8.dp,
                                color = if (isChosen) colorScheme.primary else colorScheme.outline.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invite_candidate_${user.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SmartWelcomeProfileAvatar(
                                    photoSource = user.photoBase64,
                                    contentDescription = user.fullName,
                                    persona = persona,
                                    statusBadge = badge,
                                    onClick = {
                                        if (isChosen) selectedIds.remove(user.id)
                                        else selectedIds.add(user.id)
                                    },
                                    avatarSize = 38.dp,
                                    showStatusBadge = false
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.fullName,
                                        fontFamily = tajawal,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = buildString {
                                        append(user.role.arabicTitle)
                                        if (user.specialty.isNotBlank()) append(" • ${user.specialty}")
                                        else if (user.gradeClass.isNotBlank()) append(" • ${user.gradeClass}")
                                    }
                                    Text(
                                        text = sub,
                                        fontFamily = tajawal,
                                        fontSize = 11.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Canvas selection check circle
                                Box(
                                    modifier = Modifier.size(22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val activeColor = colorScheme.primary
                                    val mutedColor = colorScheme.onSurfaceVariant
                                    Canvas(modifier = Modifier.size(22.dp)) {
                                        val r = size.minDimension * 0.44f
                                        val c = Offset(size.width / 2f, size.height / 2f)
                                        if (isChosen) {
                                            drawCircle(color = activeColor, radius = r, center = c)
                                        } else {
                                            drawCircle(
                                                color = mutedColor.copy(alpha = 0.55f),
                                                radius = r,
                                                center = c,
                                                style = Stroke(width = 1.8.dp.toPx())
                                            )
                                        }
                                    }
                                    if (isChosen) {
                                        StudioCheckCanvasIcon(tint = Color.White, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.8.dp, color = colorScheme.outlineVariant.copy(alpha = 0.45f))

            val canSubmit = !isSending && selectedIds.isNotEmpty()
            Surface(
                onClick = {
                    if (canSubmit) {
                        val chosen = eligibleAbsentUsers.filter { it.id in selectedIds }
                        if (chosen.isNotEmpty()) {
                            onSendInvites(chosen)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = if (canSubmit) BroadcastRichEmerald else colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("send_urgent_invites_confirm_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    StudioBellCanvasIcon(
                        tint = if (canSubmit) Color.White else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isSending -> "جارٍ إرسال التنبيه العاجل..."
                            selectedIds.isEmpty() -> "اختر عضواً واحداً على الأقل"
                            else -> "إرسال تنبيه عاجل للدخول (${selectedIds.size})"
                        },
                        fontFamily = tajawal,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (canSubmit) Color.White else colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
