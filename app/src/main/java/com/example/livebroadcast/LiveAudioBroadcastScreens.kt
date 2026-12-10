package com.example.livebroadcast
import androidx.compose.foundation.layout.imePadding

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import android.webkit.JavascriptInterface
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupervisorAccount
import com.example.util.SystemNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.model.AppSection
import com.example.model.NotificationType
import com.example.model.SchoolConfig
import com.example.model.UserAccount
import com.example.model.UserRole
import com.example.ui.components.DailyStatusBadgeSpec
import com.example.ui.components.SmartWelcomeProfileAvatar
import com.example.ui.components.formatCleanDate
import com.example.ui.components.resolveSmartAvatarPersona
import com.example.ui.theme.ArabicFontLoader
import com.example.viewmodel.SchoolViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.PI

/**
 * Main Live Audio Broadcast Hub Screen ("مركز البث الصوتي المباشر").
 * - Displays GlassAcousticSpectrumHeader
 * - Shows active live rooms strictly scoped to the current user's audience
 * - Shows calm Canvas empty state when no live session is active
 * - Allows Principal (or delegated co-host supervisor) to launch a new broadcast via ModalBottomSheet
 * - Displays organized past sessions archive formatted with formatCleanDate
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveAudioBroadcastHubScreen(
    viewModel: SchoolViewModel,
    onEnterRoom: (LiveAudioRoom) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val students by viewModel.students.collectAsState()
    val allRooms by LiveAudioBroadcastCloudStore.rooms.collectAsState()
    val isSyncing by LiveAudioBroadcastCloudStore.isSyncing.collectAsState()
    val quotaConfig by LiveAudioQuotaStore.quotaConfig.collectAsState()
    var showQuotaDialog by remember { mutableStateOf(false) }

    val cleanSchoolId = schoolConfig.schoolId.ifBlank { "default_school" }
    LaunchedEffect(cleanSchoolId) {
        LiveAudioBroadcastCloudStore.startObservingSchool(context, cleanSchoolId)
        LiveAudioBroadcastCloudStore.fetchZegoConfig(context)
        LiveAudioQuotaStore.fetchQuota(context, cleanSchoolId)
    }

    val linkedStudent = remember(currentUser, students) {
        val uid = currentUser?.linkedStudentId.orEmpty()
        if (uid.isNotBlank()) students.firstOrNull { it.id == uid } else null
    }
    val parentChildren = remember(currentUser, students) {
        val user = currentUser
        if (user?.role == UserRole.PARENT) viewModel.getChildrenForParent(user) else emptyList()
    }

    val visibleRooms = remember(allRooms, currentUser, linkedStudent, parentChildren) {
        allRooms.filter { room ->
            isUserIncludedInRoom(room, currentUser, linkedStudent, parentChildren)
        }
    }
    val activeLiveRooms = remember(visibleRooms) {
        visibleRooms.filter { it.isLive }
    }
    val pastEndedRooms = remember(visibleRooms) {
        visibleRooms.filter { !it.isLive }.take(25)
    }

    val teachingStaff = remember(accounts) {
        accounts.filter {
            it.role == UserRole.TEACHER && it.isActive && !it.isEffectiveBusDriver
        }
    }

    val canLaunchNewBroadcast = remember(currentUser, allRooms) {
        val user = currentUser ?: return@remember false
        when (user.role) {
            UserRole.ADMIN -> true
            UserRole.TEACHER -> user.canModerateActivities || allRooms.any { it.coHosts.contains(user.id) }
            else -> false
        }
    }

    val isPrincipal = currentUser?.role == UserRole.ADMIN
    var showCreateSheet by remember { mutableStateOf(false) }
    var showPastHistoryDialog by remember { mutableStateOf(false) }
    var isDeletingHistory by remember { mutableStateOf(false) }
    var pendingDeletePastRoom by remember { mutableStateOf<LiveAudioRoom?>(null) }
    var bannedEntryRoomTitle by remember { mutableStateOf<String?>(null) }

    fun attemptEnterRoom(room: LiveAudioRoom) {
        val uid = currentUser?.id.orEmpty()
        if (!isPrincipal && uid.isNotBlank() && room.isUserBanned(uid)) {
            bannedEntryRoomTitle = room.title
            return
        }
        onEnterRoom(room)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_audio_broadcast_hub_screen"),
        contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) Full-Bleed Sharp-Edge Educational Broadcast Banner (0.dp horizontal outer padding)
        item(key = "header_glass_studio") {
            GlassAcousticSpectrumHeader(
                schoolName = schoolConfig.schoolName,
                activeLiveCount = activeLiveRooms.size
            )
        }

        // 2) Principal / Authorized Supervisor Launch Action Bar + Quick Archive Button
        item(key = "teacher_daily_quota_banner") { TeacherDailyQuotaBannerCard(quotaConfig, allRooms, currentUser) { showQuotaDialog = true } }
        item(key = "launch_broadcast_action") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canLaunchNewBroadcast) {
                    SpringBroadcastButton(
                        text = "بدء بث صوتي جديد",
                        icon = Icons.Filled.Podcasts,
                        onClick = { val r = LiveAudioQuotaStore.remainingSecondsForTeacher(quotaConfig, allRooms, currentUser); if (r != null && r <= 0L) viewModel.showToastAlert("انتهى رصيد البث اليومي المسموح لك (${quotaConfig.allowedMinutesForTeacher(currentUser?.id.orEmpty())} دقيقة)", isSuccess = false) else showCreateSheet = true },
                        height = 48.dp,
                        cornerRadius = 15.dp,
                        modifier = Modifier.weight(1f),
                        testTagName = "start_new_broadcast_button"
                    )
                } else {
                    Surface(
                        onClick = { showPastHistoryDialog = true },
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_open_history_dialog_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "سجل البثوث السابقة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "سجل البثوث السابقة (${pastEndedRooms.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (canLaunchNewBroadcast) {
                    Surface(
                        onClick = { showPastHistoryDialog = true },
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hub_open_history_dialog_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "سجل البثوث",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "السجل",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        scope.launch {
                            LiveAudioBroadcastCloudStore.refreshRoomsFromCloud(context, cleanSchoolId)
                        }
                    },
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_live_rooms_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث جلسات البث",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 3) Active Live Room(s) OR Calm Acoustic Empty State
        if (activeLiveRooms.isNotEmpty()) {
            item(key = "active_rooms_section_label") {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PulsingLiveDotCanvas(size = 12.dp)
                    Text(
                        text = "الجلسات المباشرة الآن",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            items(activeLiveRooms, key = { "active_${it.id}" }) { room ->
                ActiveLiveRoomHubCard(
                    room = room,
                    currentUser = currentUser,
                    schoolConfig = schoolConfig,
                    onEnterClick = { attemptEnterRoom(room) },
                    onShareClick = {
                        scope.launch {
                            val ok = LiveBroadcastShareHelper.shareLiveBroadcastInviteCard(
                                context = context,
                                room = room,
                                schoolName = schoolConfig.schoolName
                            )
                            if (!ok) {
                                viewModel.showToastAlert("تعذّر فتح نافذة المشاركة حالياً", isSuccess = false)
                            }
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            item(key = "calm_empty_state") {
                CalmAcousticEmptyStateCard(
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 4) Organized Archive of Past Sessions
        if (pastEndedRooms.isNotEmpty()) {
            item(key = "past_sessions_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "سجل الجلسات السابقة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    TextButton(
                        onClick = { showPastHistoryDialog = true },
                        modifier = Modifier.testTag("hub_manage_past_sessions_btn")
                    ) {
                        Text(
                            text = if (isPrincipal) "إدارة السجل" else "عرض الكل",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items(pastEndedRooms, key = { "ended_${it.id}" }) { pastRoom ->
                PastBroadcastSessionCard(
                    room = pastRoom,
                    schoolConfig = schoolConfig,
                    isPrincipal = isPrincipal,
                    onRequestDelete = { pendingDeletePastRoom = pastRoom },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item(key = "hub_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showPastHistoryDialog) {
        PastBroadcastsHistoryDialog(
            endedRooms = pastEndedRooms,
            isPrincipal = isPrincipal,
            isProcessingDelete = isDeletingHistory,
            onDeleteSingle = { roomToDelete ->
                isDeletingHistory = true
                scope.launch {
                    LiveAudioBroadcastCloudStore.deleteRoomFromHistory(context, cleanSchoolId, roomToDelete.id)
                    isDeletingHistory = false
                    viewModel.showToastAlert("تم حذف البث من السجل بنجاح", isSuccess = true)
                }
            },
            onClearAll = {
                isDeletingHistory = true
                scope.launch {
                    val count = LiveAudioBroadcastCloudStore.clearAllEndedHistory(context, cleanSchoolId)
                    isDeletingHistory = false
                    viewModel.showToastAlert("تم مسح $count من سجل البثوث السابقة بنجاح", isSuccess = true)
                }
            },
            onDismiss = { showPastHistoryDialog = false }
        )
    }

    pendingDeletePastRoom?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeletePastRoom = null },
            title = { Text("تأكيد حذف البث من السجل", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "هل تريد حذف جلسة «${target.title}» نهائياً من سجل البثوث السابقة؟",
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDel = target
                        pendingDeletePastRoom = null
                        scope.launch {
                            LiveAudioBroadcastCloudStore.deleteRoomFromHistory(context, cleanSchoolId, toDel.id)
                            viewModel.showToastAlert("تم حذف البث من السجل", isSuccess = true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCoralEnd),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("حذف نهائي", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePastRoom = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    bannedEntryRoomTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { bannedEntryRoomTitle = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = null,
                    tint = BroadcastCoralEnd
                )
            },
            title = { Text("تعذّر الدخول لهذا البث", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "تم حظرك من الدخول إلى جلسة «$title» من قِبل إدارة المدرسة. يرجى مراجعة الإدارة لفك الحظر.",
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { bannedEntryRoomTitle = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("حسناً", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showQuotaDialog && currentUser?.role == UserRole.ADMIN) { TeacherBroadcastQuotaSettingsDialog(cleanSchoolId, accounts, allRooms, quotaConfig, { showQuotaDialog = false }) { m, ok -> viewModel.showToastAlert(m, isSuccess = ok); if (ok) showQuotaDialog = false } }
    if (showCreateSheet && currentUser != null) {
        CreateLiveBroadcastModalSheet(
            schoolConfig = schoolConfig,
            teachingStaff = teachingStaff,
            onDismiss = { showCreateSheet = false },
            onLaunchBroadcast = { title, audienceType, targetGrade, targetSection, selectedCoHosts ->
                scope.launch {
                    val host = currentUser ?: return@launch
                    val createdRoom = LiveAudioBroadcastCloudStore.createLiveRoom(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        title = title,
                        hostUser = host,
                        audienceType = audienceType,
                        targetGrade = targetGrade,
                        targetSection = targetSection,
                        coHosts = selectedCoHosts
                    )
                    showCreateSheet = false
                    if (createdRoom != null) {
                        dispatchScopedLiveBroadcastNotification(
                            viewModel = viewModel,
                            room = createdRoom
                        )
                        viewModel.showToastAlert("تم إطلاق البث الصوتي المباشر بنجاح", isSuccess = true)
                        onEnterRoom(createdRoom)
                    } else {
                        viewModel.showToastAlert("تعذّر إنشاء غرفة البث الصوتي، حاول مجدداً", isSuccess = false)
                    }
                }
            }
        )
    }
}

@Composable
private fun ActiveLiveRoomHubCard(
    room: LiveAudioRoom,
    currentUser: UserAccount?,
    schoolConfig: SchoolConfig,
    onEnterClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val isHostOrCoHost = remember(room, currentUser) {
        isUserHostOrCoHost(room, currentUser)
    }
    val hostRoleEnum = remember(room.hostRole) {
        runCatching { UserRole.valueOf(room.hostRole) }.getOrDefault(UserRole.ADMIN)
    }
    val hostPersona = remember(hostRoleEnum, room.hostGender, schoolConfig.schoolGenderType, room.hostName) {
        resolveSmartAvatarPersona(
            role = hostRoleEnum,
            gender = room.hostGender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = room.hostName
        )
    }
    val hostRingBadge = remember {
        DailyStatusBadgeSpec(
            label = "مباشر",
            ringColors = listOf(EduBroadcastPrimary, EduBroadcastPrimaryLight),
            pillBackground = EduBroadcastPrimary,
            pillBorder = Color.White,
            pillTextColor = Color.White,
            dotColor = Color(0xFFEF4444),
            pulseDot = true
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_live_room_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmartWelcomeProfileAvatar(
                    photoSource = room.hostAvatarUrl,
                    contentDescription = room.hostName,
                    persona = hostPersona,
                    statusBadge = hostRingBadge,
                    onClick = onEnterClick,
                    avatarSize = 56.dp,
                    showStatusBadge = false
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFEF4444).copy(alpha = if (isDark) 0.25f else 0.12f),
                            border = BorderStroke(0.8.dp, Color(0xFFEF4444).copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PulsingLiveDotCanvas(size = 9.dp)
                                Text(
                                    text = "مباشر الآن",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = room.audienceDisplayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onSurface
                    )

                    Text(
                        text = "بإشراف: ${room.hostName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatCleanDate(room.resolvedCreatedDateForDisplay()),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                if (room.coHosts.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SupervisorAccount,
                            contentDescription = null,
                            tint = BroadcastGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "مشرفون مساعدون: ${room.coHosts.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpringBroadcastButton(
                    text = if (isHostOrCoHost) "دخول كمشرف" else "انضمام للاستماع",
                    icon = if (isHostOrCoHost) Icons.Filled.Mic else Icons.Filled.Headphones,
                    onClick = onEnterClick,
                    height = 48.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.weight(1f),
                    testTagName = if (isHostOrCoHost) "enter_as_host_btn" else "join_listen_btn"
                )

                Surface(
                    onClick = onShareClick,
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) EduBroadcastNightSurfaceMuted else EduBroadcastDaySurfaceMuted,
                    border = BorderStroke(1.dp, if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hub_share_live_room_${room.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudioShareCanvasIcon(
                            tint = if (isDark) Color(0xFF34D399) else EduBroadcastPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PastBroadcastSessionCard(
    room: LiveAudioRoom,
    schoolConfig: SchoolConfig,
    isPrincipal: Boolean = false,
    onRequestDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val hostRoleEnum = remember(room.hostRole) {
        runCatching { UserRole.valueOf(room.hostRole) }.getOrDefault(UserRole.ADMIN)
    }
    val hostPersona = remember(hostRoleEnum, room.hostGender, schoolConfig.schoolGenderType, room.hostName) {
        resolveSmartAvatarPersona(
            role = hostRoleEnum,
            gender = room.hostGender,
            schoolGenderType = schoolConfig.schoolGenderType,
            fullName = room.hostName
        )
    }
    val calmBadge = remember {
        DailyStatusBadgeSpec(
            label = "منتهي",
            ringColors = listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1)),
            pillBackground = Color(0xFF64748B),
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) EduBroadcastNightCard else EduBroadcastDayCard
        ),
        border = BorderStroke(1.dp, if (isDark) EduBroadcastNightBorder else EduBroadcastDayBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmartWelcomeProfileAvatar(
                photoSource = room.hostAvatarUrl,
                contentDescription = room.hostName,
                persona = hostPersona,
                statusBadge = calmBadge,
                onClick = {},
                avatarSize = 44.dp,
                showStatusBadge = false
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "${room.hostName} • ${room.audienceDisplayLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "المدة: ${room.formattedDurationArabic()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• ${formatParticipantsCountArabic(room.totalParticipantsCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) BroadcastGoldLight else Color(0xFF92600A),
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = formatCleanDate(room.resolvedCreatedDateForDisplay()),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            if (isPrincipal) {
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("hub_delete_past_room_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "حذف الجلسة من السجل",
                        tint = if (isDark) Color(0xFFFCA5A5) else BroadcastCoralEnd,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "منتهية",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Create Broadcast ModalBottomSheet (24.dp top corners).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateLiveBroadcastModalSheet(
    schoolConfig: SchoolConfig,
    teachingStaff: List<UserAccount>,
    onDismiss: () -> Unit,
    onLaunchBroadcast: (
        title: String,
        audienceType: LiveRoomAudienceType,
        targetGrade: String,
        targetSection: String,
        coHosts: List<String>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableGrades = remember(schoolConfig) {
        schoolConfig.registeredClasses.ifEmpty {
            schoolConfig.schoolStage.defaultClasses
        }
    }
    val availableSections = remember(schoolConfig) {
        val base = schoolConfig.registeredSections.ifEmpty { listOf("أ", "ب", "ج", "د") }
        listOf("الكل") + base.distinct()
    }

    var title by remember { mutableStateOf("") }
    var selectedAudience by remember { mutableStateOf(LiveRoomAudienceType.ALL) }
    var selectedGrade by remember(availableGrades) { mutableStateOf(availableGrades.firstOrNull().orEmpty()) }
    var selectedSection by remember { mutableStateOf("الكل") }
    val selectedCoHosts = remember { mutableStateListOf<String>() }
    var validationError by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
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
                    Icon(
                        imageVector = Icons.Filled.Podcasts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "إطلاق بث صوتي مباشر جديد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق"
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = ""
                },
                label = { Text("عنوان البث الصوتي") },
                placeholder = { Text("مثال: الاجتماع الدوري لأولياء الأمور") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_broadcast_title_input")
            )

            // Uniform-height audience chips (Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "تحديد الفئة المستهدفة للبث",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveRoomAudienceType.entries.forEach { audience ->
                        val isSelected = selectedAudience == audience
                        Surface(
                            onClick = { selectedAudience = audience },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) BroadcastGoldLight else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("audience_chip_${audience.key}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = audience.arabicLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Conditional Grade & Section Pickers when "صف محدّد" is selected
            AnimatedVisibility(
                visible = selectedAudience == LiveRoomAudienceType.CLASS,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "اختيار الصف المستهدف",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableGrades) { grade ->
                            val picked = selectedGrade == grade
                            Surface(
                                onClick = { selectedGrade = grade },
                                shape = RoundedCornerShape(12.dp),
                                color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            ) {
                                Text(
                                    text = grade,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "اختيار الشعبة",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableSections) { sec ->
                            val picked = selectedSection == sec
                            Surface(
                                onClick = { selectedSection = sec },
                                shape = RoundedCornerShape(12.dp),
                                color = if (picked) BroadcastGoldAccent else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (picked) BroadcastGoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            ) {
                                Text(
                                    text = if (sec == "الكل") "جميع الشعب" else "شعبة $sec",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (picked) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Optional Co-Hosts Multi-Select with SmartWelcomeProfileAvatar
            if (teachingStaff.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "تخويل مشرفين مساعدين من الكادر (اختياري)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        teachingStaff.forEach { staff ->
                            val isChosen = selectedCoHosts.contains(staff.id)
                            StaffCoHostSelectRow(
                                staff = staff,
                                schoolGenderLabel = schoolConfig.schoolGenderType,
                                isSelected = isChosen,
                                onToggle = {
                                    if (isChosen) selectedCoHosts.remove(staff.id)
                                    else selectedCoHosts.add(staff.id)
                                }
                            )
                        }
                    }
                }
            }

            if (validationError.isNotBlank()) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }

            SpringBroadcastButton(
                text = "إطلاق البث المباشر الآن",
                icon = Icons.Filled.Podcasts,
                height = 50.dp,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth(),
                testTagName = "confirm_launch_broadcast_button",
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.length < 3) {
                        validationError = "يرجى كتابة عنوان واضح للبث الصوتي"
                        return@SpringBroadcastButton
                    }
                    if (selectedAudience == LiveRoomAudienceType.CLASS && selectedGrade.isBlank()) {
                        validationError = "يرجى اختيار الصف المستهدف"
                        return@SpringBroadcastButton
                    }
                    onLaunchBroadcast(
                        cleanTitle,
                        selectedAudience,
                        selectedGrade,
                        if (selectedSection == "الكل") "" else selectedSection,
                        selectedCoHosts.toList()
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun StaffCoHostSelectRow(
    staff: UserAccount,
    schoolGenderLabel: String,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val persona = remember(staff.id, staff.gender, schoolGenderLabel, staff.fullName) {
        resolveSmartAvatarPersona(
            role = staff.role,
            gender = staff.gender,
            schoolGenderType = schoolGenderLabel,
            fullName = staff.fullName
        )
    }
    val badgeSpec = remember(isSelected) {
        DailyStatusBadgeSpec(
            label = if (isSelected) "مشرف" else "كادر",
            ringColors = if (isSelected) {
                listOf(BroadcastGoldAccent, BroadcastRichEmerald)
            } else {
                listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0))
            },
            pillBackground = BroadcastDeepEmerald,
            pillBorder = Color.White,
            pillTextColor = Color.White
        )
    }

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.2.dp else 0.8.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmartWelcomeProfileAvatar(
                photoSource = staff.photoBase64,
                contentDescription = staff.fullName,
                persona = persona,
                statusBadge = badgeSpec,
                onClick = onToggle,
                avatarSize = 40.dp,
                showStatusBadge = false
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = staff.fullName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (staff.specialty.isNotBlank()) {
                    Text(
                        text = staff.specialty,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (isSelected) "مختار كمشرف" else "اختيار كمشرف",
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Ultra-lightweight 3-method one-shot JavaScript bridge exposed inside the headless Zego WebView.
 * ZERO repeated audio-level streaming — callbacks fire strictly on discrete room/mic events.
 */
private class MadrasatiBroadcastJsBridge(
    private val onJoined: () -> Unit,
    private val onError: (String) -> Unit,
    private val onMicChanged: (Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onRoomJoined() {
        mainHandler.post { onJoined() }
    }

    @JavascriptInterface
    fun onRoomError(message: String?) {
        val clean = message.orEmpty().trim().ifBlank { "تعذّر الاتصال بمحرك البث الصوتي" }
        mainHandler.post { onError(clean) }
    }

    @JavascriptInterface
    fun onMicStateChanged(isMicOn: Boolean) {
        mainHandler.post { onMicChanged(isMicOn) }
    }
}

private fun Context.findHostActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private val detachedPresenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Interactive 100% Arabic Spaces-Style Live Audio Broadcast Room Screen:
 * - Preserves the ZEGOCLOUD WebRTC audio engine completely hidden in the background (zero English UI).
 * - Enforces strict Listener-by-default policy: only the Host/Principal or explicitly authorized speakers
 *   can access the microphone. Listeners see only "طلب التحدث (رفع اليد)" and "مغادرة البث".
 * - Instant real-time enforcement of Principal moderation: Authorize/Revoke Speak, Mute (forces back to Listener),
 *   Kick, Ban/Unban, Urgent Member Invite, and End Broadcast.
 * - Routes WebRTC audio cleanly to the external phone loudspeaker via Android AudioManager.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveAudioBroadcastRoomScreen(
    initialRoom: LiveAudioRoom,
    viewModel: SchoolViewModel,
    onExitRoom: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by viewModel.currentUser.collectAsState()
    val schoolConfig by viewModel.schoolConfig.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val students by viewModel.students.collectAsState()
    val allRooms by LiveAudioBroadcastCloudStore.rooms.collectAsState()
    val zegoConfig by LiveAudioBroadcastCloudStore.zegoConfig.collectAsState()

    val cleanSchoolId = schoolConfig.schoolId.ifBlank { initialRoom.schoolId.ifBlank { "default_school" } }
    val liveRoom = remember(allRooms, initialRoom) {
        allRooms.firstOrNull { it.id == initialRoom.id } ?: initialRoom
    }
    val roomSessionEnteredAt = remember(initialRoom.id) { System.currentTimeMillis() }

    val currentUserId = currentUser?.id.orEmpty()
    val isPrincipalOrCreator = remember(liveRoom.hostId, currentUser) {
        val user = currentUser ?: return@remember false
        user.id == liveRoom.hostId || user.role == UserRole.ADMIN
    }
    val isMutedByAdmin = remember(liveRoom.mutedUserIds, currentUserId, isPrincipalOrCreator) {
        !isPrincipalOrCreator && currentUserId.isNotBlank() && liveRoom.isUserMuted(currentUserId)
    }
    val isBannedByAdmin = remember(liveRoom.bannedUserIds, currentUserId, isPrincipalOrCreator) {
        !isPrincipalOrCreator && currentUserId.isNotBlank() && liveRoom.isUserBanned(currentUserId)
    }
    val isKickedByAdmin = remember(liveRoom.kickedUsers, currentUserId, isPrincipalOrCreator, roomSessionEnteredAt) {
        !isPrincipalOrCreator && currentUserId.isNotBlank() && liveRoom.kickedAtForUser(currentUserId) > roomSessionEnteredAt
    }

    // Strict Speaking Policy: ONLY Host/Admin or explicitly authorized non-muted Co-Host can speak
    val canSpeakNow = remember(liveRoom.hostId, liveRoom.coHosts, liveRoom.mutedUserIds, currentUser, isMutedByAdmin) {
        val u = currentUser ?: return@remember false
        !isMutedByAdmin && liveRoom.canParticipantSpeak(u.id, u.role.name)
    }
    val hasSelfRaisedHand = remember(liveRoom.handRaisedUserIds, currentUserId) {
        currentUserId.isNotBlank() && liveRoom.hasRaisedHand(currentUserId)
    }
    val pendingHandRaiseCount = remember(liveRoom.handRaisedUserIds, liveRoom.activeParticipants) {
        liveRoom.handRaisedUserIds.count { uid -> liveRoom.activeParticipants.containsKey(uid) }
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (!granted) {
            permissionDeniedOnce = true
        }
    }

    // Native Audio Router & Studio Audio State
    val audioRouter = remember(context) { BroadcastAudioRouter(context) }
    val activeAudioRoute by audioRouter.currentRoute.collectAsState()
    var isLocalMicOn by remember(initialRoom.id) { mutableStateOf(canSpeakNow) }
    var connectionState by remember { mutableStateOf(AudioEngineConnectionState.CONNECTING) }
    var connectionErrorText by remember { mutableStateOf<String?>(null) }
    var engineReloadNonce by remember { mutableIntStateOf(0) }
    var showPromotionBanner by remember(initialRoom.id) { mutableStateOf(false) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isWebViewDestroyed by remember { mutableStateOf(false) }
    var showEndBroadcastConfirm by remember { mutableStateOf(false) }
    var showLeaveBroadcastConfirm by remember { mutableStateOf(false) }
    var showStudioManageSheet by remember { mutableStateOf(false) }
    var showCoHostManagerSheet by remember { mutableStateOf(false) }
    var showModerationSheet by remember { mutableStateOf(false) }
    var showUrgentInviteSheet by remember { mutableStateOf(false) }
    var isSendingUrgentInvites by remember { mutableStateOf(false) }
    var hasAutoClosedForEnded by remember { mutableStateOf(false) }
    var removalReasonDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Effective speaker mode inside WebView (true ONLY when authorized AND RECORD_AUDIO is granted)
    val isSpeakerEngineMode = canSpeakNow && hasAudioPermission
    val latestSpeakerEngineMode by rememberUpdatedState(isSpeakerEngineMode)
    val latestHasAudioPermission by rememberUpdatedState(hasAudioPermission)
    val latestLocalMicOn by rememberUpdatedState(isLocalMicOn)

    // Role epoch increments on every promotion to speaker to generate a unique Zego userID (zero Duplicate Login Kick)
    var roleEpoch by remember(initialRoom.id) { mutableIntStateOf(if (isSpeakerEngineMode) 1 else 0) }
    var previousSpeakerEngineMode by remember(initialRoom.id) { mutableStateOf(isSpeakerEngineMode) }
    LaunchedEffect(isSpeakerEngineMode) {
        if (isSpeakerEngineMode && !previousSpeakerEngineMode) {
            roleEpoch += 1
        }
        previousSpeakerEngineMode = isSpeakerEngineMode
    }

    fun teardownWebViewSafely() {
        if (isWebViewDestroyed) return
        isWebViewDestroyed = true
        val wv = webViewRef
        webViewRef = null
        if (wv != null) {
            runCatching {
                wv.evaluateJavascript("window.destroyZegoRoom && window.destroyZegoRoom();", null)
            }
            runCatching {
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.onPause()
                wv.removeAllViews()
                wv.destroy()
            }
        }
    }

    fun stopNativeAudioInfrastructure() {
        audioRouter.release()
        LiveAudioForegroundService.stop(context)
    }

    fun leaveRoomCleanly() {
        teardownWebViewSafely()
        stopNativeAudioInfrastructure()
        if (currentUserId.isNotBlank()) {
            val appCtx = context.applicationContext
            val rid = liveRoom.id
            detachedPresenceScope.launch {
                LiveAudioBroadcastCloudStore.recordParticipantLeft(appCtx, cleanSchoolId, rid, currentUserId)
            }
        }
        onExitRoom()
    }

    // Keep screen gently awake using WindowManager flag (ZERO manual WakeLock!)
    DisposableEffect(context) {
        val hostWindow = context.findHostActivity()?.window
        runCatching { hostWindow?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        onDispose {
            runCatching { hostWindow?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        }
    }

    // Start native BroadcastAudioRouter & Foreground Service ONCE ONLY on room entry
    DisposableEffect(liveRoom.id) {
        audioRouter.start()
        LiveAudioForegroundService.start(
            context = context,
            roomTitle = liveRoom.title,
            isSpeaker = isSpeakerEngineMode
        )
        onDispose {
            stopNativeAudioInfrastructure()
        }
    }

    // Re-assert audio route once WebRTC connects or speaker mode transitions
    LaunchedEffect(connectionState, isSpeakerEngineMode, activeAudioRoute) {
        audioRouter.reapplyCurrentRoute()
        if (connectionState == AudioEngineConnectionState.CONNECTED) {
            delay(500L)
            audioRouter.reapplyCurrentRoute()
        }
    }

    // Fetch latest Zego config & request RECORD_AUDIO for Host / Authorized Speaker (never blocks Listeners!)
    LaunchedEffect(Unit) {
        LiveAudioBroadcastCloudStore.fetchZegoConfig(context)
    }
    val roomQuotaCfg by LiveAudioQuotaStore.quotaConfig.collectAsState()
    LaunchedEffect(cleanSchoolId) { LiveAudioQuotaStore.fetchQuota(context, cleanSchoolId) }
    var warned5m by remember(liveRoom.id) { mutableStateOf(false) }
    var warned1m by remember(liveRoom.id) { mutableStateOf(false) }
    var autoEnded by remember(liveRoom.id) { mutableStateOf(false) }
    LaunchedEffect(liveRoom.id, liveRoom.isLive, roomQuotaCfg, currentUser?.id) {
        val u = currentUser ?: return@LaunchedEffect
        if (!liveRoom.isLive || u.role != UserRole.TEACHER || liveRoom.hostId != u.id || !roomQuotaCfg.enabled) return@LaunchedEffect
        var tick = 0
        while (liveRoom.isLive && !autoEnded) {
            if (tick > 0 && tick % 30 == 0) LiveAudioQuotaStore.fetchQuota(context, cleanSchoolId)
            val rem = LiveAudioQuotaStore.remainingSecondsForTeacher(LiveAudioQuotaStore.quotaConfig.value, LiveAudioBroadcastCloudStore.rooms.value, u) ?: break
            if (rem in 61L..300L && !warned5m) { warned5m = true; viewModel.showToastAlert("تنبيه: متبقي أقل من 5 دقائق من وقت البث اليومي", isSuccess = false) }
            if (rem in 1L..60L && !warned1m) { warned1m = true; viewModel.showToastAlert("تنبيه: متبقي أقل من دقيقة — سينتهي البث تلقائياً", isSuccess = false) }
            if (rem <= 0L) {
                autoEnded = true
                viewModel.showToastAlert("انتهى الوقت اليومي المسموح لك — تم إنهاء البث الصوتي تلقائياً", isSuccess = false)
                LiveAudioBroadcastCloudStore.endLiveRoom(context, cleanSchoolId, liveRoom.id)
                leaveRoomCleanly()
                break
            }
            tick++; delay(1000L)
        }
    }

    LaunchedEffect(canSpeakNow, hasAudioPermission) {
        if (canSpeakNow && !hasAudioPermission) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Auto-dismiss promotion welcome banner smoothly after 7 seconds
    LaunchedEffect(showPromotionBanner) {
        if (showPromotionBanner) {
            delay(7000L)
            showPromotionBanner = false
        }
    }

    // React instantaneously when speaker authorization is granted, revoked, or muted by Principal
    var previousCanSpeak by remember(initialRoom.id) { mutableStateOf(canSpeakNow) }
    LaunchedEffect(canSpeakNow, isMutedByAdmin) {
        if (canSpeakNow != previousCanSpeak) {
            if (canSpeakNow) {
                isLocalMicOn = true
                if (!isPrincipalOrCreator) {
                    showPromotionBanner = true
                }
                viewModel.showToastAlert("أنت الآن على المنصة — ميكروفونك مفتوح وصوتك مسموع", isSuccess = true)
            } else {
                isLocalMicOn = false
                showPromotionBanner = false
                runCatching {
                    webViewRef?.evaluateJavascript(
                        "window.forceHardMuteAndStopMic && window.forceHardMuteAndStopMic();",
                        null
                    )
                }
                if (currentUserId.isNotBlank()) {
                    LiveAudioBroadcastCloudStore.updateParticipantMicState(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        userId = currentUserId,
                        isMicOn = false,
                        isSpeaking = false
                    )
                }
                viewModel.showToastAlert(
                    if (isMutedByAdmin) "تم كتم صوتك وإعادتك لوضع المستمع من قِبل الإدارة"
                    else "تم سحب صلاحية التحدث وإعادتك لوضع المستمع",
                    isSuccess = false
                )
            }
            previousCanSpeak = canSpeakNow
        }
    }

    // Register participant presence in DB on join
    LaunchedEffect(liveRoom.id, currentUser?.id, isBannedByAdmin, isKickedByAdmin) {
        val user = currentUser
        if (user != null && liveRoom.isLive && !isBannedByAdmin && !isKickedByAdmin) {
            LiveAudioBroadcastCloudStore.recordParticipantJoined(
                context = context,
                rawSchoolId = cleanSchoolId,
                roomId = liveRoom.id,
                user = user,
                initialMicOn = isSpeakerEngineMode && isLocalMicOn
            )
        }
    }

    // Sync local mic ON/OFF state to cloud ONLY on real mic toggle or promotion/demotion
    LaunchedEffect(liveRoom.id, currentUserId, isSpeakerEngineMode, isLocalMicOn, liveRoom.isLive) {
        if (currentUserId.isNotBlank() && liveRoom.isLive && !isBannedByAdmin && !isKickedByAdmin) {
            val effectiveMic = isSpeakerEngineMode && isLocalMicOn
            LiveAudioBroadcastCloudStore.updateParticipantMicState(
                context = context,
                rawSchoolId = cleanSchoolId,
                roomId = liveRoom.id,
                userId = currentUserId,
                isMicOn = effectiveMic,
                isSpeaking = false
            )
        }
    }

    // Real-time Admin Ban Enforcement
    LaunchedEffect(isBannedByAdmin) {
        if (isBannedByAdmin && removalReasonDialog == null) {
            teardownWebViewSafely()
            stopNativeAudioInfrastructure()
            removalReasonDialog = "تم حظرك من هذا البث" to
                "قامت إدارة المدرسة بحظرك من دخول غرفة البث الحالية. لا يمكنك إعادة الدخول لهذا البث إلا في حال فك الحظر من قِبل الإدارة."
        }
    }

    // Real-time Admin Kick Enforcement
    LaunchedEffect(isKickedByAdmin) {
        if (isKickedByAdmin && removalReasonDialog == null) {
            teardownWebViewSafely()
            stopNativeAudioInfrastructure()
            removalReasonDialog = "تم إخراجك من غرفة البث" to
                "قامت إدارة المدرسة بإخراجك من هذه الجلسة الصوتية. يمكنك الانضمام إلى البثوث الصوتية القادمة لاحقاً."
        }
    }

    // Real-time termination watcher: immediately close room when status becomes "ended"
    LaunchedEffect(liveRoom.status) {
        if (!liveRoom.isLive && !hasAutoClosedForEnded && removalReasonDialog == null) {
            hasAutoClosedForEnded = true
            teardownWebViewSafely()
            stopNativeAudioInfrastructure()
            viewModel.showToastAlert("انتهى البث الصوتي المباشر", isSuccess = true)
            onExitRoom()
        }
    }

    // Guaranteed cleanup + presence unregister when leaving composable
    DisposableEffect(liveRoom.id, currentUserId) {
        onDispose {
            teardownWebViewSafely()
            stopNativeAudioInfrastructure()
            if (currentUserId.isNotBlank()) {
                val appCtx = context.applicationContext
                val rid = liveRoom.id
                detachedPresenceScope.launch {
                    LiveAudioBroadcastCloudStore.recordParticipantLeft(appCtx, cleanSchoolId, rid, currentUserId)
                }
            }
        }
    }

    BackHandler {
        if (removalReasonDialog != null) {
            removalReasonDialog = null
            leaveRoomCleanly()
        } else if (isPrincipalOrCreator) {
            showEndBroadcastConfirm = true
        } else {
            showLeaveBroadcastConfirm = true
        }
    }

    val teachingStaff = remember(accounts) {
        accounts.filter { it.role == UserRole.TEACHER && it.isActive && !it.isEffectiveBusDriver }
    }

    // Eligible school members NOT currently present in the broadcast (for "تنبيه عضو للدخول")
    val eligibleAbsentUsers = remember(
        accounts,
        students,
        liveRoom.activeParticipants,
        liveRoom.bannedUserIds,
        currentUserId,
        liveRoom.targetAudience,
        liveRoom.targetGrade,
        liveRoom.targetSection
    ) {
        accounts.filter { user ->
            if (!user.isActive || user.id.isBlank() || user.id == currentUserId) return@filter false
            if (liveRoom.activeParticipants.containsKey(user.id)) return@filter false
            if (liveRoom.isUserBanned(user.id)) return@filter false
            val linked = user.linkedStudentId.takeIf { it.isNotBlank() }?.let { lid ->
                students.firstOrNull { it.id == lid }
            }
            val children = if (user.role == UserRole.PARENT) viewModel.getChildrenForParent(user) else emptyList()
            isUserIncludedInRoom(liveRoom, user, linked, children)
        }.sortedWith(
            compareBy<UserAccount> {
                when (it.role) {
                    UserRole.ADMIN -> 0
                    UserRole.TEACHER -> 1
                    UserRole.PARENT -> 2
                    UserRole.STUDENT -> 3
                }
            }.thenBy { it.fullName }
        )
    }

    // Headless Zego GroupCall (Audio-Only) engine HTML.
    // Reloads ONLY on roomId / isSpeakerEngineMode / roleEpoch / engineReloadNonce — NEVER on mic mute/unmute!
    val effectiveAppId = zegoConfig.appId.takeIf { it > 0L } ?: DEFAULT_ZEGO_APP_ID
    val effectiveSecret = zegoConfig.serverSecret.ifBlank { DEFAULT_ZEGO_SERVER_SECRET }
    val zegoRoomId = remember(liveRoom.id, liveRoom.schoolId) { liveRoom.buildZegoRoomId() }
    val cleanBaseUserId = remember(currentUser?.id, currentUser?.username) { buildCleanZegoUserId(currentUser) }
    val zegoScopedUserId = remember(cleanBaseUserId, isSpeakerEngineMode, roleEpoch) {
        if (isSpeakerEngineMode) "${cleanBaseUserId}_spk_${roleEpoch.coerceAtLeast(1)}"
        else "${cleanBaseUserId}_aud"
    }
    val displayName = remember(currentUser?.fullName, currentUser?.role) {
        currentUser?.fullName?.ifBlank { currentUser?.role?.arabicTitle } ?: "مشارك"
    }

    val reloadSignature = remember(
        effectiveAppId,
        effectiveSecret,
        zegoRoomId,
        zegoScopedUserId,
        isSpeakerEngineMode,
        engineReloadNonce
    ) {
        "$effectiveAppId|$zegoRoomId|$zegoScopedUserId|$isSpeakerEngineMode|$engineReloadNonce"
    }

    val htmlContent = remember(reloadSignature, displayName) {
        buildHeadlessZegoAudioEngineHtml(
            appId = effectiveAppId,
            serverSecret = effectiveSecret,
            roomId = zegoRoomId,
            scopedUserId = zegoScopedUserId,
            userDisplayName = displayName,
            isSpeakerAllowed = isSpeakerEngineMode
        )
    }
    var loadedSignature by remember(initialRoom.id) { mutableStateOf("") }

    // Safe role-transition reload: destroy old Zego session and wait 350ms before loading new session
    LaunchedEffect(reloadSignature, webViewRef, isWebViewDestroyed) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isWebViewDestroyed || loadedSignature == reloadSignature) return@LaunchedEffect
        val isTransition = loadedSignature.isNotEmpty()
        loadedSignature = reloadSignature
        connectionState = AudioEngineConnectionState.CONNECTING
        connectionErrorText = null
        if (isTransition) {
            runCatching {
                wv.evaluateJavascript("window.destroyZegoRoom && window.destroyZegoRoom();", null)
            }
            delay(360L)
        }
        if (!isWebViewDestroyed && webViewRef === wv) {
            runCatching {
                wv.loadDataWithBaseURL(
                    "https://madrasati.smart.app/",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }
    }

    val tajawal = ArabicFontLoader.cachedFontFamily
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val roomRootBackground = if (isDarkTheme) EduBroadcastNightBg else EduBroadcastDayBg

    // ONE SINGLE lightweight animation clock for the entire Broadcast Room screen.
    // Kept as State<Float> (NOT delegated) so LiveAudioBroadcastRoomScreen NEVER recomposes per frame!
    val studioClock = rememberInfiniteTransition(label = "studio_master_clock")
    val masterPhaseState = studioClock.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "studio_master_phase"
    )

    // Root container: Layer 0 = 1dp invisible WebRTC audio engine; Layer 1 = Unified Day/Night Educational Room Scaffold
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(roomRootBackground)
            .testTag("live_audio_broadcast_room_screen")
    ) {
        // Layer 0: Hidden Background ZEGOCLOUD GroupCall (Audio-Only) WebRTC Audio Engine
        if (removalReasonDialog == null && liveRoom.isLive) {
            AndroidView(
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0.01f)
                    .testTag("zego_live_audio_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(2, 2)
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        isClickable = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        setOnTouchListener { _, _ -> true }
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowContentAccess = true
                            useWideViewPort = false
                            loadWithOverviewMode = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        }
                        addJavascriptInterface(
                            MadrasatiBroadcastJsBridge(
                                onJoined = {
                                    connectionState = AudioEngineConnectionState.CONNECTED
                                    connectionErrorText = null
                                    if (latestSpeakerEngineMode) {
                                        runCatching {
                                            evaluateJavascript(
                                                "window.setMadrasatiMicEnabled && window.setMadrasatiMicEnabled(${if (latestLocalMicOn) "true" else "false"});",
                                                null
                                            )
                                        }
                                    }
                                },
                                onError = { errMsg ->
                                    connectionState = AudioEngineConnectionState.ERROR
                                    connectionErrorText = errMsg
                                },
                                onMicChanged = { micOn ->
                                    val next = if (!latestSpeakerEngineMode) false else micOn
                                    if (isLocalMicOn != next) {
                                        isLocalMicOn = next
                                    }
                                }
                            ),
                            "MadrasatiBroadcastBridge"
                        )
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (!latestSpeakerEngineMode) {
                                    view?.evaluateJavascript(
                                        "window.forceHardMuteAndStopMic && window.forceHardMuteAndStopMic();",
                                        null
                                    )
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                request?.let { req ->
                                    val allowCapture = latestSpeakerEngineMode && latestHasAudioPermission
                                    val approved = req.resources.filter { res ->
                                        when (res) {
                                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> allowCapture
                                            PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> true
                                            else -> false
                                        }
                                    }.toTypedArray()
                                    runCatching {
                                        if (approved.isNotEmpty()) {
                                            req.grant(approved)
                                        } else {
                                            req.deny()
                                        }
                                    }
                                }
                            }
                        }
                        webViewRef = this
                    }
                },
                update = { _ ->
                    // Reload lifecycle is managed asynchronously by LaunchedEffect(reloadSignature) with 360ms destroy guard
                }
            )
        }

        // Layer 1: Unified Day & Night Educational Broadcast Room Scaffold
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                EducationalStudioTopBar(
                    room = liveRoom,
                    isPrincipalOrCreator = isPrincipalOrCreator,
                    pendingHandRaiseCount = pendingHandRaiseCount,
                    connectionState = connectionState,
                    masterPhaseState = masterPhaseState,
                    onRequestBack = {
                        if (isPrincipalOrCreator) showEndBroadcastConfirm = true
                        else showLeaveBroadcastConfirm = true
                    },
                    onShareBroadcast = {
                        scope.launch {
                            val ok = LiveBroadcastShareHelper.shareLiveBroadcastInviteCard(
                                context = context,
                                room = liveRoom,
                                schoolName = schoolConfig.schoolName
                            )
                            if (!ok) {
                                viewModel.showToastAlert("تعذّر فتح نافذة المشاركة حالياً", isSuccess = false)
                            }
                        }
                    },
                    onOpenStudioManageSheet = { showStudioManageSheet = true }
                )
            },
            bottomBar = {
                if (removalReasonDialog == null) {
                    Column(modifier = Modifier.fillMaxWidth().imePadding()) {
                        LiveBroadcastCommentsOverlay(
                            schoolId = cleanSchoolId,
                            streamKey = "audio_${liveRoom.id}",
                            currentUser = currentUser,
                            isVideoOverlay = false,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            onAlert = { msg, ok -> viewModel.showToastAlert(msg, isSuccess = ok) }
                        )
                        CleanModernStudioDock(
                        canSpeakNow = canSpeakNow,
                        isPrincipalOrCreator = isPrincipalOrCreator,
                        isMutedByAdmin = isMutedByAdmin,
                        hasAudioPermission = hasAudioPermission,
                        isLocalMicOn = isLocalMicOn,
                        hasSelfRaisedHand = hasSelfRaisedHand,
                        pendingHandRaiseCount = pendingHandRaiseCount,
                        activeAudioRoute = activeAudioRoute,
                        masterPhaseState = masterPhaseState,
                        onToggleMic = {
                            if (!canSpeakNow) return@CleanModernStudioDock
                            if (!hasAudioPermission) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                return@CleanModernStudioDock
                            }
                            val nextMic = !isLocalMicOn
                            isLocalMicOn = nextMic
                            runCatching {
                                webViewRef?.evaluateJavascript(
                                    "window.setMadrasatiMicEnabled && window.setMadrasatiMicEnabled(${if (nextMic) "true" else "false"});",
                                    null
                                )
                            }
                        },
                        onCycleAudioRoute = {
                            val chosen = audioRouter.cycleRoute()
                            viewModel.showToastAlert(
                                "تم تحويل مخرج الصوت إلى: ${chosen.arabicLabel}",
                                isSuccess = true
                            )
                        },
                        onToggleRaiseHand = {
                            if (currentUserId.isBlank() || canSpeakNow || isMutedByAdmin) return@CleanModernStudioDock
                            val wasRaised = hasSelfRaisedHand
                            if (!wasRaised && !hasAudioPermission) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                            scope.launch {
                                LiveAudioBroadcastCloudStore.toggleRaiseHand(
                                    context = context,
                                    rawSchoolId = cleanSchoolId,
                                    roomId = liveRoom.id,
                                    userId = currentUserId
                                )
                                viewModel.showToastAlert(
                                    if (wasRaised) "تم إلغاء طلب التحدث"
                                    else "تم رفع يدك للمداخلة — في انتظار إذن المعلم",
                                    isSuccess = true
                                )
                            }
                        },
                        onOpenModeration = {
                            if (isPrincipalOrCreator) showModerationSheet = true
                        },
                        onRequestEndOrLeave = {
                            if (isPrincipalOrCreator) showEndBroadcastConfirm = true
                            else showLeaveBroadcastConfirm = true
                        }
                        )
                    }
                }
            }
        ) { innerPadding ->
            if (removalReasonDialog != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else {
                EducationalStudioStageBody(
                    room = liveRoom,
                    currentUserId = currentUserId,
                    schoolConfig = schoolConfig,
                    isPrincipalOrCreator = isPrincipalOrCreator,
                    isMutedByAdmin = isMutedByAdmin,
                    canSpeakNow = canSpeakNow,
                    hasAudioPermission = hasAudioPermission,
                    permissionDeniedOnce = permissionDeniedOnce,
                    isLocalMicOn = isLocalMicOn,
                    connectionState = connectionState,
                    connectionErrorText = connectionErrorText,
                    showPromotionBanner = showPromotionBanner,
                    masterPhaseState = masterPhaseState,
                    contentPadding = innerPadding,
                    onDismissPromotionBanner = { showPromotionBanner = false },
                    onRetryConnection = {
                        engineReloadNonce += 1
                    },
                    onRequestMicPermission = {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenAppSettings = {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        }
                    },
                    onGrantSpeak = { participant ->
                        scope.launch {
                            LiveAudioBroadcastCloudStore.grantSpeakerPermission(
                                context = context,
                                rawSchoolId = cleanSchoolId,
                                roomId = liveRoom.id,
                                targetUserId = participant.userId
                            )
                            viewModel.showToastAlert(
                                "تم تخويل ${participant.fullName} للتحدث ومنحه الميكروفون",
                                isSuccess = true
                            )
                        }
                    },
                    onDeclineSpeakRequest = { participant ->
                        scope.launch {
                            LiveAudioBroadcastCloudStore.declineSpeakRequest(
                                context = context,
                                rawSchoolId = cleanSchoolId,
                                roomId = liveRoom.id,
                                targetUserId = participant.userId
                            )
                            viewModel.showToastAlert(
                                "تم رفض طلب التحدث من ${participant.fullName}",
                                isSuccess = true
                            )
                        }
                    },
                    onOpenModerationForParticipant = {
                        if (isPrincipalOrCreator) {
                            showModerationSheet = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Top-Bar "الإدارة" Unified Day/Night Action Sheet (Principal / Host ONLY)
    if (showStudioManageSheet && isPrincipalOrCreator) {
        StudioManagementActionSheet(
            pendingHandRaiseCount = pendingHandRaiseCount,
            activeParticipantsCount = liveRoom.activeParticipants.size.coerceAtLeast(1),
            onOpenModeration = { showModerationSheet = true },
            onOpenUrgentInvite = { showUrgentInviteSheet = true },
            onOpenCoHostManager = { showCoHostManagerSheet = true },
            onDismiss = { showStudioManageSheet = false }
        )
    }

    // Recipient Kick / Ban Explanation Dialog (blocking until acknowledged)
    removalReasonDialog?.let { (dialogTitle, dialogBody) ->
        AlertDialog(
            onDismissRequest = {
                removalReasonDialog = null
                leaveRoomCleanly()
            },
            icon = {
                StudioBlockCanvasIcon(
                    tint = BroadcastCoralEnd,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text(text = dialogTitle, fontFamily = tajawal, fontWeight = FontWeight.ExtraBold) },
            text = { Text(text = dialogBody, fontFamily = tajawal, lineHeight = 22.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        removalReasonDialog = null
                        leaveRoomCleanly()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCoralEnd),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("acknowledge_kicked_or_banned_btn")
                ) {
                    Text("العودة", fontFamily = tajawal, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Leave Broadcast Arabic Confirmation Dialog (Listeners & Co-Host Speakers)
    if (showLeaveBroadcastConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveBroadcastConfirm = false },
            title = {
                Text(
                    text = "مغادرة غرفة البث الصوتي",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "هل تريد مغادرة البث الصوتي المباشر الآن؟ يمكنك العودة للاستماع ما دامت الجلسة مستمرة.",
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveBroadcastConfirm = false
                        leaveRoomCleanly()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCoralEnd),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_leave_broadcast_dialog_btn")
                ) {
                    Text("نعم، مغادرة البث", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveBroadcastConfirm = false }) {
                    Text("البقاء في البث", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // End Broadcast Confirmation Dialog (Principal / Host)
    if (showEndBroadcastConfirm) {
        AlertDialog(
            onDismissRequest = { showEndBroadcastConfirm = false },
            title = {
                Text(
                    text = "إنهاء البث الصوتي المباشر",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "هل تريد إنهاء هذا البث الصوتي للجميع الآن؟ سيتم إغلاق الغرفة تلقائياً لدى جميع المستمعين والمشرفين وحفظ الجلسة مع مدتها في السجل.",
                    lineHeight = 22.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndBroadcastConfirm = false
                        hasAutoClosedForEnded = true
                        teardownWebViewSafely()
                        stopNativeAudioInfrastructure()
                        scope.launch {
                            LiveAudioBroadcastCloudStore.endLiveRoom(context, cleanSchoolId, liveRoom.id)
                            viewModel.showToastAlert("انتهى البث الصوتي المباشر وتم حفظه في السجل", isSuccess = true)
                            onExitRoom()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastCoralEnd),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_end_broadcast_dialog_btn")
                ) {
                    Text("إنهاء للجميع", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            showEndBroadcastConfirm = false
                            leaveRoomCleanly()
                        }
                    ) {
                        Text("مغادرة فقط")
                    }
                    TextButton(onClick = { showEndBroadcastConfirm = false }) {
                        Text("إلغاء")
                    }
                }
            }
        )
    }

    // Participants & Moderation Sheet (Principal / Creator)
    if (showModerationSheet && isPrincipalOrCreator) {
        RoomParticipantsModerationSheet(
            room = liveRoom,
            currentUserId = currentUserId,
            allAccounts = accounts,
            schoolConfig = schoolConfig,
            onGrantSpeak = { participant ->
                scope.launch {
                    LiveAudioBroadcastCloudStore.grantSpeakerPermission(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = participant.userId
                    )
                    viewModel.showToastAlert("تم تخويل ${participant.fullName} للتحدث فوراً", isSuccess = true)
                }
            },
            onRevokeSpeak = { participant ->
                scope.launch {
                    LiveAudioBroadcastCloudStore.revokeSpeakerPermission(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = participant.userId
                    )
                    viewModel.showToastAlert("تم سحب صلاحية التحدث من ${participant.fullName} وإعادته لمستمع", isSuccess = true)
                }
            },
            onDeclineSpeakRequest = { participant ->
                scope.launch {
                    LiveAudioBroadcastCloudStore.declineSpeakRequest(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = participant.userId
                    )
                    viewModel.showToastAlert("تم رفض طلب التحدث من ${participant.fullName}", isSuccess = true)
                }
            },
            onToggleMute = { participant ->
                scope.launch {
                    val wasMuted = liveRoom.isUserMuted(participant.userId)
                    LiveAudioBroadcastCloudStore.toggleMuteParticipant(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = participant.userId
                    )
                    viewModel.showToastAlert(
                        if (wasMuted) "تم إلغاء كتم صوت ${participant.fullName}"
                        else "تم كتم صوت ${participant.fullName} وإعادته لوضع المستمع فوراً",
                        isSuccess = true
                    )
                }
            },
            onKick = { participant ->
                scope.launch {
                    LiveAudioBroadcastCloudStore.kickParticipant(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = participant.userId
                    )
                    viewModel.showToastAlert("تم إخراج ${participant.fullName} من غرفة البث", isSuccess = true)
                }
            },
            onBan = { participant ->
                scope.launch {
                    LiveAudioBroadcastCloudStore.banParticipant(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = participant.userId,
                        targetFullName = participant.fullName
                    )
                    viewModel.showToastAlert("تم حظر ${participant.fullName} من هذا البث", isSuccess = true)
                }
            },
            onUnban = { uid, displayName ->
                scope.launch {
                    LiveAudioBroadcastCloudStore.unbanParticipant(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targetUserId = uid
                    )
                    viewModel.showToastAlert("تم فك الحظر عن $displayName بنجاح", isSuccess = true)
                }
            },
            onDismiss = { showModerationSheet = false }
        )
    }

    // Urgent Member Invite Sheet ("تنبيه عضو للدخول")
    if (showUrgentInviteSheet && isPrincipalOrCreator) {
        UrgentMemberInviteSheet(
            eligibleAbsentUsers = eligibleAbsentUsers,
            schoolConfig = schoolConfig,
            isSending = isSendingUrgentInvites,
            onSendInvites = { chosenUsers ->
                isSendingUrgentInvites = true
                scope.launch {
                    val senderDisplay = currentUser?.fullName?.ifBlank { "إدارة المدرسة" } ?: "إدارة المدرسة"
                    val sent = LiveAudioBroadcastCloudStore.sendUrgentInvites(
                        context = context,
                        rawSchoolId = cleanSchoolId,
                        roomId = liveRoom.id,
                        targets = chosenUsers,
                        senderName = senderDisplay
                    )
                    chosenUsers.forEach { target ->
                        viewModel.pushNotification(
                            title = "تنبيه عاجل: مطلوب حضورك في البث المباشر",
                            body = "تدعوك $senderDisplay للانضمام فوراً إلى بث «${liveRoom.title}»",
                            type = NotificationType.REPORT,
                            targetUserId = target.id,
                            targetSection = AppSection.LIVE_AUDIO_BROADCAST.name,
                            isUrgent = true,
                            priority = "high"
                        )
                    }
                    isSendingUrgentInvites = false
                    showUrgentInviteSheet = false
                    viewModel.showToastAlert(
                        "تم إرسال تنبيه عاجل للدخول إلى ${sent.size} من الأعضاء",
                        isSuccess = true
                    )
                }
            },
            onDismiss = { showUrgentInviteSheet = false }
        )
    }

    // Co-Host / Authorized Speakers Management Sheet (Principal / Host)
    if (showCoHostManagerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val workingCoHosts = remember(liveRoom.coHosts) {
            mutableStateListOf<String>().apply { addAll(liveRoom.coHosts) }
        }
        var isUpdatingCoHosts by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showCoHostManagerSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "إدارة وتخويل المتحدثين والمشرفين المساعدين",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "أي كادر يتم تخويله هنا يحصل فوراً على صلاحية التحدث وفتح الميكروفون، وفور إزالة التحديد يُغلق الميكروفون لديه ويعود لمستمع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (teachingStaff.isEmpty()) {
                    Text(
                        text = "لا توجد حسابات كادر تدريسي نشطة حالياً في المدرسة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(teachingStaff, key = { it.id }) { staff ->
                            val isChosen = workingCoHosts.contains(staff.id)
                            StaffCoHostSelectRow(
                                staff = staff,
                                schoolGenderLabel = schoolConfig.schoolGenderType,
                                isSelected = isChosen,
                                onToggle = {
                                    if (isChosen) workingCoHosts.remove(staff.id)
                                    else workingCoHosts.add(staff.id)
                                }
                            )
                        }
                    }
                }

                SpringBroadcastButton(
                    text = if (isUpdatingCoHosts) "جارٍ الحفظ..." else "حفظ صلاحيات التحدث",
                    icon = Icons.Filled.SupervisorAccount,
                    enabled = !isUpdatingCoHosts,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "save_cohosts_sheet_button",
                    onClick = {
                        isUpdatingCoHosts = true
                        scope.launch {
                            LiveAudioBroadcastCloudStore.updateRoomCoHosts(
                                context = context,
                                rawSchoolId = cleanSchoolId,
                                roomId = liveRoom.id,
                                newCoHosts = workingCoHosts.toList()
                            )
                            isUpdatingCoHosts = false
                            showCoHostManagerSheet = false
                            viewModel.showToastAlert("تم تحديث قائمة المتحدثين المخوّلين فوراً", isSuccess = true)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Dispatches an instant in-app + system notification scoped strictly to the broadcast's targetAudience.
 */
private fun dispatchScopedLiveBroadcastNotification(
    viewModel: SchoolViewModel,
    room: LiveAudioRoom
) {
    val notifTitle = "بث صوتي مباشر الآن"
    val notifBody = "${room.title} • بإشراف ${room.hostName} (${room.audienceDisplayLabel})"
    when (room.audienceType) {
        LiveRoomAudienceType.STAFF -> {
            viewModel.pushNotification(
                title = notifTitle,
                body = notifBody,
                type = NotificationType.REPORT,
                targetRole = UserRole.TEACHER.name,
                targetSection = AppSection.LIVE_AUDIO_BROADCAST.name,
                isUrgent = true,
                priority = "high"
            )
        }
        LiveRoomAudienceType.CLASS -> {
            viewModel.pushNotification(
                title = notifTitle,
                body = notifBody,
                type = NotificationType.REPORT,
                targetGradeClass = room.targetGrade,
                targetSectionName = room.targetSection,
                targetSection = AppSection.LIVE_AUDIO_BROADCAST.name,
                isUrgent = true,
                priority = "high"
            )
        }
        LiveRoomAudienceType.ALL -> {
            viewModel.pushNotification(
                title = notifTitle,
                body = notifBody,
                type = NotificationType.REPORT,
                targetSection = AppSection.LIVE_AUDIO_BROADCAST.name,
                isUrgent = true,
                priority = "high"
            )
        }
    }
}

/**
 * Ultra-lightweight, ANR-free headless ZEGOCLOUD GroupCall (Audio-Only) WebRTC audio engine:
 * - ZERO setInterval loops, ZERO AudioContext, ZERO AnalyserNode, ZERO RMS loops, ZERO MutationObserver.
 * - Uses ONLY 3 one-shot JS bridge callbacks: onRoomJoined, onRoomError, onMicStateChanged.
 * - Listeners return a plain empty MediaStream (zero mic capture).
 * - Unlocks remote <audio>/<video> playback once inside onJoinRoom (plus one cleared safety timeout).
 */
private fun buildHeadlessZegoAudioEngineHtml(
    appId: Long,
    serverSecret: String,
    roomId: String,
    scopedUserId: String,
    userDisplayName: String,
    isSpeakerAllowed: Boolean
): String {
    val jsSecret = JSONObject.quote(serverSecret)
    val jsRoomId = JSONObject.quote(roomId)
    val jsUserId = JSONObject.quote(scopedUserId)
    val jsUserName = JSONObject.quote(userDisplayName)

    return """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <style>
    html, body, #zego-root {
      margin: 0;
      padding: 0;
      width: 1px;
      height: 1px;
      overflow: hidden;
      opacity: 0 !important;
      visibility: hidden !important;
      pointer-events: none !important;
      background: transparent !important;
    }
  </style>
</head>
<body>
  <div id="zego-root"></div>

  <script>
    (function () {
      window.__madrasatiCanSpeak = ${if (isSpeakerAllowed) "true" else "false"};
      window.__madrasatiMicDesired = ${if (isSpeakerAllowed) "true" else "false"};
      window.__madrasatiAudioTracks = [];
      window.__madrasatiDestroyed = false;
      window.__madrasatiConnectTimer = null;
      window.__madrasatiFallbackTimer = null;

      function notifyBridge(fnName, arg1) {
        try {
          if (window.__madrasatiDestroyed) return;
          if (window.MadrasatiBroadcastBridge && typeof window.MadrasatiBroadcastBridge[fnName] === "function") {
            if (typeof arg1 === "undefined") {
              window.MadrasatiBroadcastBridge[fnName]();
            } else {
              window.MadrasatiBroadcastBridge[fnName](arg1);
            }
          }
        } catch (e) {}
      }

      if (navigator.mediaDevices && typeof navigator.mediaDevices.getUserMedia === "function") {
        var origGetUserMedia = navigator.mediaDevices.getUserMedia.bind(navigator.mediaDevices);

        navigator.mediaDevices.getUserMedia = function () {
          if (!window.__madrasatiCanSpeak) {
            return Promise.resolve(new MediaStream());
          }
          return origGetUserMedia({
            audio: {
              echoCancellation: true,
              noiseSuppression: true,
              autoGainControl: true
            },
            video: false
          }).then(function (stream) {
            try {
              var tracks = stream.getAudioTracks ? stream.getAudioTracks() : [];
              tracks.forEach(function (t) {
                t.enabled = !!window.__madrasatiMicDesired;
                if (window.__madrasatiAudioTracks.indexOf(t) === -1) {
                  window.__madrasatiAudioTracks.push(t);
                }
              });
            } catch (e) {}
            return stream;
          });
        };
      }

      function syncSpeakerTrackEnabled() {
        try {
          var shouldBeOn = !!(window.__madrasatiCanSpeak && window.__madrasatiMicDesired);
          var tracks = window.__madrasatiAudioTracks || [];
          for (var i = 0; i < tracks.length; i++) {
            var t = tracks[i];
            if (!t || t.readyState === "ended") continue;
            if (!window.__madrasatiCanSpeak) {
              t.enabled = false;
              try { t.stop(); } catch (e) {}
            } else {
              t.enabled = shouldBeOn;
            }
          }
          if (!window.__madrasatiCanSpeak) {
            window.__madrasatiAudioTracks = [];
          }
        } catch (e) {}
      }

      window.setMadrasatiMicEnabled = function (enabled) {
        if (!window.__madrasatiCanSpeak) {
          window.__madrasatiMicDesired = false;
          syncSpeakerTrackEnabled();
          notifyBridge("onMicStateChanged", false);
          return;
        }
        window.__madrasatiMicDesired = !!enabled;
        syncSpeakerTrackEnabled();
        notifyBridge("onMicStateChanged", window.__madrasatiMicDesired);
      };
      window.setLocalMicEnabled = window.setMadrasatiMicEnabled;

      window.forceHardMuteAndStopMic = function () {
        window.__madrasatiCanSpeak = false;
        window.__madrasatiMicDesired = false;
        syncSpeakerTrackEnabled();
        notifyBridge("onMicStateChanged", false);
      };

      // Single one-shot remote <audio>/<video> unlock invoked strictly inside onJoinRoom
      function unlockRemoteAudioOnce() {
        if (window.__madrasatiDestroyed) return;
        try {
          var mediaEls = document.querySelectorAll("audio, video");
          for (var i = 0; i < mediaEls.length; i++) {
            var el = mediaEls[i];
            if (!el) continue;
            var srcObj = el.srcObject;
            var isLocal = false;
            if (srcObj && typeof srcObj.getAudioTracks === "function") {
              var tracks = srcObj.getAudioTracks();
              isLocal = tracks.some(function (rt) {
                return window.__madrasatiAudioTracks.indexOf(rt) !== -1;
              });
            }
            if (!isLocal) {
              el.muted = false;
              el.volume = 1.0;
              if (el.paused && (srcObj || el.src)) {
                el.play().catch(function () {});
              }
            }
          }
        } catch (e) {}
      }

      var zpInstance = null;
      var engineStarted = false;

      window.destroyZegoRoom = function () {
        window.__madrasatiDestroyed = true;
        try {
          if (window.__madrasatiConnectTimer) { clearTimeout(window.__madrasatiConnectTimer); window.__madrasatiConnectTimer = null; }
          if (window.__madrasatiFallbackTimer) { clearTimeout(window.__madrasatiFallbackTimer); window.__madrasatiFallbackTimer = null; }
        } catch (e) {}
        try {
          if (window.forceHardMuteAndStopMic) {
            window.forceHardMuteAndStopMic();
          }
          if (zpInstance && typeof zpInstance.destroy === "function") {
            zpInstance.destroy();
          }
        } catch (e) {}
        zpInstance = null;
      };

      function joinZegoAudioRoom() {
        if (engineStarted || window.__madrasatiDestroyed) return;
        engineStarted = true;
        try {
          if (typeof ZegoUIKitPrebuilt === "undefined") {
            engineStarted = false;
            notifyBridge("onRoomError", "تعذّر تحميل محرك البث الصوتي. يرجى التحقق من اتصال الإنترنت.");
            return;
          }

          var appID = Number($appId);
          var serverSecret = $jsSecret;
          var roomID = $jsRoomId;
          var userID = $jsUserId;
          var userName = $jsUserName;
          var isSpeaker = !!window.__madrasatiCanSpeak;

          var kitToken = ZegoUIKitPrebuilt.generateKitTokenForTest(
            appID,
            serverSecret,
            roomID,
            userID,
            userName
          );

          zpInstance = ZegoUIKitPrebuilt.create(kitToken);
          zpInstance.joinRoom({
            container: document.getElementById("zego-root"),
            scenario: {
              mode: ZegoUIKitPrebuilt.GroupCall
            },
            showPreJoinView: false,
            showLeavingView: false,
            showRoomTimer: false,
            showUserList: false,
            showTextChat: false,
            showAudioVideoSettingsButton: false,
            showMyCameraToggleButton: false,
            showMyMicrophoneToggleButton: false,
            showScreenSharingButton: false,
            showLayoutButton: false,
            showMoreButton: false,
            showRoomDetailsButton: false,
            showTurnOffRemoteCameraButton: false,
            showTurnOffRemoteMicrophoneButton: false,
            showRemoveUserButton: false,
            turnOnCameraWhenJoining: false,
            turnOnMicrophoneWhenJoining: isSpeaker,
            lowerLeftNotification: {
              showUserJoinAndLeave: false,
              showTextChat: false
            },
            onJoinRoom: function () {
              unlockRemoteAudioOnce();
              notifyBridge("onRoomJoined");
              if (!window.__madrasatiCanSpeak) {
                window.forceHardMuteAndStopMic();
              } else {
                syncSpeakerTrackEnabled();
              }
            },
            onLeaveRoom: function () {
              if (!window.__madrasatiDestroyed) {
                window.destroyZegoRoom();
              }
            }
          });

          window.__madrasatiConnectTimer = setTimeout(function () {
            if (!window.__madrasatiDestroyed) {
              unlockRemoteAudioOnce();
              notifyBridge("onRoomJoined");
            }
          }, 2000);
        } catch (err) {
          engineStarted = false;
          notifyBridge("onRoomError", "حدث خطأ أثناء تشغيل محرك البث الصوتي. تأكد من الاتصال بالإنترنت.");
        }
      }

      function loadZegoSdkWithFallback() {
        var primaryUrl = "https://cdn.jsdelivr.net/npm/@zegocloud/zego-uikit-prebuilt/zego-uikit-prebuilt.js";
        var fallbackUrl = "https://unpkg.com/@zegocloud/zego-uikit-prebuilt/zego-uikit-prebuilt.js";
        var fallbackTriggered = false;

        function loadFallback() {
          if (fallbackTriggered || typeof ZegoUIKitPrebuilt !== "undefined" || window.__madrasatiDestroyed) return;
          fallbackTriggered = true;
          var fbScript = document.createElement("script");
          fbScript.src = fallbackUrl;
          fbScript.async = true;
          fbScript.onload = function () { joinZegoAudioRoom(); };
          fbScript.onerror = function () {
            if (typeof ZegoUIKitPrebuilt === "undefined") {
              notifyBridge("onRoomError", "تعذّر الاتصال بخادم البث الصوتي. يرجى التحقق من الإنترنت.");
            }
          };
          document.head.appendChild(fbScript);
        }

        var primaryScript = document.createElement("script");
        primaryScript.src = primaryUrl;
        primaryScript.async = true;
        primaryScript.onload = function () { joinZegoAudioRoom(); };
        primaryScript.onerror = function () { loadFallback(); };
        document.head.appendChild(primaryScript);

        window.__madrasatiFallbackTimer = setTimeout(function () {
          if (typeof ZegoUIKitPrebuilt === "undefined" && !engineStarted && !window.__madrasatiDestroyed) {
            loadFallback();
          }
        }, 4000);
      }

      window.addEventListener("beforeunload", function () {
        window.destroyZegoRoom();
      });

      if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", loadZegoSdkWithFallback);
      } else {
        loadZegoSdkWithFallback();
      }
    })();
  </script>
</body>
</html>
""".trimIndent()
}
