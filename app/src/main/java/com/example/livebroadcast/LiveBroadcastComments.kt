package com.example.livebroadcast

import com.example.model.FirebaseConfigConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UserAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class LiveBroadcastComment(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderRole: String,
    val text: String,
    val createdAt: Long
)

object LiveBroadcastCommentStore {
    const val COOLDOWN_MS = 120_000L
    private const val NODE = "live_broadcast_comments"
    private val lastSentMap = ConcurrentHashMap<String, Long>()

    private fun clean(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun cooldownKey(schoolId: String, streamKey: String, userId: String): String =
        "${clean(schoolId)}|${clean(streamKey)}|${userId.trim()}"

    fun remainingCooldownSeconds(
        schoolId: String,
        streamKey: String,
        userId: String,
        comments: List<LiveBroadcastComment>,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        if (userId.isBlank()) return 0L
        val localLast = lastSentMap[cooldownKey(schoolId, streamKey, userId)] ?: 0L
        val remoteLast = comments.filter { it.senderId == userId }.maxOfOrNull { it.createdAt } ?: 0L
        val last = maxOf(localLast, remoteLast)
        if (last <= 0L) return 0L
        val remMs = (last + COOLDOWN_MS) - nowMs
        return if (remMs > 0L) (remMs + 999L) / 1000L else 0L
    }

    suspend fun fetchComments(schoolId: String, streamKey: String): List<LiveBroadcastComment> =
        withContext(Dispatchers.IO) {
            val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
            val url = "$base/$NODE/${clean(schoolId)}/${clean(streamKey)}.json"
            val body = runCatching {
                val conn = (URL(url).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
            }.getOrNull() ?: return@withContext emptyList()

            if (body.isBlank() || body == "null") return@withContext emptyList()
            val list = mutableListOf<LiveBroadcastComment>()
            runCatching {
                val root = JSONObject(body)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = root.optJSONObject(k) ?: continue
                    val txt = o.optString("text").trim()
                    if (txt.isEmpty()) continue
                    list.add(
                        LiveBroadcastComment(
                            id = o.optString("id").ifBlank { k },
                            senderId = o.optString("senderId").trim(),
                            senderName = o.optString("senderName").ifBlank { "مستخدم" },
                            senderRole = o.optString("senderRole").trim(),
                            text = txt,
                            createdAt = o.optLong("createdAt", 0L)
                        )
                    )
                }
            }
            list.sortedBy { it.createdAt }.takeLast(45)
        }

    suspend fun sendComment(
        schoolId: String,
        streamKey: String,
        user: UserAccount,
        rawText: String,
        currentComments: List<LiveBroadcastComment>
    ): Result<LiveBroadcastComment> = withContext(Dispatchers.IO) {
        val text = rawText.trim().take(180)
        if (text.isEmpty()) return@withContext Result.failure(IllegalArgumentException("اكتب تعليقاً أولاً"))

        val remSec = remainingCooldownSeconds(schoolId, streamKey, user.id, currentComments)
        if (remSec > 0L) {
            val mm = remSec / 60
            val ss = remSec % 60
            return@withContext Result.failure(
                IllegalStateException("يمكنك إرسال تعليق جديد بعد %02d:%02d".format(mm, ss))
            )
        }

        val now = System.currentTimeMillis()
        val cid = "c_${now}_${UUID.randomUUID().toString().take(6)}"
        val comment = LiveBroadcastComment(
            id = cid,
            senderId = user.id,
            senderName = user.fullName.ifBlank { "مستخدم" },
            senderRole = user.role.name,
            text = text,
            createdAt = now
        )
        val payload = JSONObject().apply {
            put("id", comment.id)
            put("senderId", comment.senderId)
            put("senderName", comment.senderName)
            put("senderRole", comment.senderRole)
            put("text", comment.text)
            put("createdAt", comment.createdAt)
        }.toString()

        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
        val url = "$base/$NODE/${clean(schoolId)}/${clean(streamKey)}/$cid.json"
        val ok = runCatching {
            val conn = (URL(url).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
                requestMethod = "PUT"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        }.getOrDefault(false)

        if (ok) {
            lastSentMap[cooldownKey(schoolId, streamKey, user.id)] = now
            Result.success(comment)
        } else {
            Result.failure(IllegalStateException("تعذر إرسال التعليق، تحقق من الإنترنت"))
        }
    }
}

@Composable
fun LiveBroadcastCommentsOverlay(
    schoolId: String,
    streamKey: String,
    currentUser: UserAccount?,
    modifier: Modifier = Modifier,
    isVideoOverlay: Boolean = true,
    onAlert: (String, Boolean) -> Unit = { _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var comments by remember(schoolId, streamKey) { mutableStateOf<List<LiveBroadcastComment>>(emptyList()) }
    var draft by remember(schoolId, streamKey) { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(true) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(schoolId, streamKey) {
        if (schoolId.isBlank() || streamKey.isBlank()) return@LaunchedEffect
        while (true) {
            val latest = LiveBroadcastCommentStore.fetchComments(schoolId, streamKey)
            if (latest.size != comments.size || latest.lastOrNull()?.id != comments.lastOrNull()?.id) {
                comments = latest
            }
            delay(3000L)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(comments.size, isExpanded) {
        if (isExpanded && comments.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(comments.lastIndex) }
        }
    }

    val remSec = remember(comments, currentUser?.id, nowMs, schoolId, streamKey) {
        val uid = currentUser?.id.orEmpty()
        LiveBroadcastCommentStore.remainingCooldownSeconds(schoolId, streamKey, uid, comments, nowMs)
    }
    val cooldownLabel = remember(remSec) { "%02d:%02d".format(remSec / 60, remSec % 60) }

    val panelBg = if (isVideoOverlay) Color(0x9906111C) else Color(0xEE081B29)
    val borderCol = if (isVideoOverlay) Color.White.copy(alpha = 0.16f) else Color(0xFF34D399).copy(alpha = 0.30f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(panelBg)
            .border(1.dp, borderCol, RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isExpanded = !isExpanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.ChatBubbleOutline,
                contentDescription = null,
                tint = Color(0xFF34D399),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "التعليقات المباشرة (${comments.size})",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (remSec > 0L) {
                Surface(
                    color = Color(0xFFF59E0B).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "التالي بعد $cooldownLabel",
                        color = Color(0xFFFBBF24),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = Color(0xFFCBD5E1),
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (comments.isEmpty()) {
                    Text(
                        text = "لا توجد تعليقات بعد — اكتب أول تعليق مباشر",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (isVideoOverlay) 125.dp else 112.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(comments, key = { it.id }) { item ->
                            val roleAccent = when (item.senderRole.uppercase()) {
                                "ADMIN" -> Color(0xFFFBBF24)
                                "TEACHER" -> Color(0xFF34D399)
                                else -> Color(0xFF38BDF8)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 3.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(roleAccent)
                                )
                                Spacer(Modifier.width(7.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.senderName,
                                        color = roleAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.text,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (currentUser != null) {
                    val canSendNow = !isSending && remSec <= 0L && draft.trim().isNotEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = if (remSec > 0L) "يمكنك التعليق مجدداً بعد $cooldownLabel" else "اكتب تعليقاً مباشراً (تعليق كل دقيقتين)...",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { if (it.length <= 180) draft = it },
                                enabled = !isSending && remSec <= 0L,
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                cursorBrush = SolidColor(Color(0xFF34D399)),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSendNow) Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF0284C7)))
                                    else Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                                )
                                .clickable(enabled = !isSending) {
                                    if (remSec > 0L) {
                                        onAlert("يمكنك ترك تعليق واحد كل دقيقتين — المتبقي $cooldownLabel", false)
                                        return@clickable
                                    }
                                    val txt = draft.trim()
                                    if (txt.isEmpty()) return@clickable
                                    isSending = true
                                    scope.launch {
                                        val res = LiveBroadcastCommentStore.sendComment(
                                            schoolId = schoolId,
                                            streamKey = streamKey,
                                            user = currentUser,
                                            rawText = txt,
                                            currentComments = comments
                                        )
                                        isSending = false
                                        res.onSuccess { added ->
                                            draft = ""
                                            comments = (comments + added).distinctBy { it.id }.takeLast(45)
                                            nowMs = System.currentTimeMillis()
                                        }.onFailure { err ->
                                            onAlert(err.message ?: "تعذر إرسال التعليق", false)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Default.Send,
                                    contentDescription = "إرسال",
                                    tint = if (canSendNow) Color.White else Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
