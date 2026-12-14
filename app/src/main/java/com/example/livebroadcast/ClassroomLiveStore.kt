package com.example.livebroadcast

import com.example.model.FirebaseConfigConstants
import com.example.model.StudentRecord
import com.example.model.UserAccount
import com.example.model.UserRole
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

const val DEFAULT_YT_CLIENT_ID = ""
const val DEFAULT_YT_CLIENT_SECRET = ""

data class TeacherBroadcastWindow(
    val isTimeRestricted: Boolean = false,
    val startTime: String = "08:00",
    val endTime: String = "14:00"
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("isTimeRestricted", isTimeRestricted)
        put("startTime", startTime)
        put("endTime", endTime)
    }
    companion object {
        fun fromJson(o: JSONObject?): TeacherBroadcastWindow {
            if (o == null) return TeacherBroadcastWindow()
            return TeacherBroadcastWindow(
                isTimeRestricted = o.optBoolean("isTimeRestricted", false),
                startTime = o.optString("startTime", "08:00").ifBlank { "08:00" },
                endTime = o.optString("endTime", "14:00").ifBlank { "14:00" }
            )
        }
    }
}

data class BroadcastPoolChannel(
    val id: String = "",
    val label: String = "",
    val clientId: String = "",
    val clientSecret: String = "",
    val refreshToken: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val isActive: Boolean = true,
    val dailyUsageCount: Int = 0,
    val dailyUsageDate: String = "",
    val updatedAt: Long = 0L
) {
    val isConnected: Boolean
        get() = clientId.isNotBlank() && clientSecret.isNotBlank() && refreshToken.isNotBlank()
    fun effectiveUsageFor(todayIso: String): Int =
        if (dailyUsageDate == todayIso) dailyUsageCount else 0

    companion object {
        fun fromJson(fallbackId: String, o: JSONObject?): BroadcastPoolChannel? {
            if (o == null) return null
            return BroadcastPoolChannel(
                id = o.optString("id").ifBlank { fallbackId },
                label = o.optString("label").trim(),
                clientId = o.optString("clientId").trim(),
                clientSecret = o.optString("clientSecret").trim(),
                refreshToken = o.optString("refreshToken").trim(),
                channelId = o.optString("channelId").trim(),
                channelTitle = o.optString("channelTitle").trim(),
                isActive = o.optBoolean("isActive", true),
                dailyUsageCount = o.optInt("dailyUsageCount", 0),
                dailyUsageDate = o.optString("dailyUsageDate").trim(),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }
    }
}

data class GlobalBroadcastPoolConfig(
    val isGlobalEnabled: Boolean = true,
    val channels: List<BroadcastPoolChannel> = emptyList(),
    val updatedAt: Long = 0L
) {
    val activeConnectedChannels: List<BroadcastPoolChannel>
        get() = channels.filter { it.isActive && it.isConnected }
    val isReady: Boolean
        get() = isGlobalEnabled && activeConnectedChannels.isNotEmpty()

    companion object {
        fun fromJson(o: JSONObject?): GlobalBroadcastPoolConfig {
            if (o == null) return GlobalBroadcastPoolConfig(isGlobalEnabled = false)
            val list = mutableListOf<BroadcastPoolChannel>()
            o.optJSONObject("channels")?.let { co ->
                val keys = co.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    BroadcastPoolChannel.fromJson(k, co.optJSONObject(k))?.let { list.add(it) }
                }
            }
            return GlobalBroadcastPoolConfig(
                isGlobalEnabled = o.optBoolean("isGlobalEnabled", true),
                channels = list.sortedBy { it.updatedAt },
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }
    }
}

data class ClassroomYouTubeConfig(
    val isEnabled: Boolean = true,
    val clientId: String = DEFAULT_YT_CLIENT_ID,
    val clientSecret: String = DEFAULT_YT_CLIENT_SECRET,
    val refreshToken: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val restrictToAllowedTeachers: Boolean = false,
    val allowedTeacherIds: List<String> = emptyList(),
    val teacherSchedules: Map<String, TeacherBroadcastWindow> = emptyMap(),
    val defaultLessonDurationMinutes: Int = 45,
    val teacherLessonDurations: Map<String, Int> = emptyMap(),
    val updatedAt: Long = 0L
) {
    fun effectiveDurationMinutesFor(user: UserAccount?): Int {
        if (user == null) return defaultLessonDurationMinutes.coerceIn(0, 180)
        return (teacherLessonDurations[user.id] ?: defaultLessonDurationMinutes).coerceIn(0, 180)
    }
    val isConnected: Boolean
        get() = clientId.isNotBlank() && clientSecret.isNotBlank() && refreshToken.isNotBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("isEnabled", isEnabled)
        put("restrictToAllowedTeachers", restrictToAllowedTeachers)
        put("allowedTeacherIds", JSONArray(allowedTeacherIds))
        put("teacherSchedules", JSONObject().apply {
            teacherSchedules.forEach { (tid, w) -> put(tid, w.toJson()) }
        })
        put("defaultLessonDurationMinutes", defaultLessonDurationMinutes.coerceIn(0, 180))
        put("teacherLessonDurations", JSONObject().apply {
            teacherLessonDurations.forEach { (tid, mins) -> if (tid.isNotBlank()) put(tid, mins.coerceIn(0, 180)) }
        })
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(o: JSONObject?): ClassroomYouTubeConfig {
            if (o == null) return ClassroomYouTubeConfig()
            val ids = mutableListOf<String>()
            o.optJSONArray("allowedTeacherIds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { ids.add(it) }
                }
            }
            val sched = LinkedHashMap<String, TeacherBroadcastWindow>()
            o.optJSONObject("teacherSchedules")?.let { so ->
                val keys = so.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    sched[k] = TeacherBroadcastWindow.fromJson(so.optJSONObject(k))
                }
            }
            val durs = LinkedHashMap<String, Int>()
            o.optJSONObject("teacherLessonDurations")?.let { dm ->
                val dk = dm.keys()
                while (dk.hasNext()) {
                    val k = dk.next()
                    durs[k] = dm.optInt(k, 45).coerceIn(0, 180)
                }
            }
            return ClassroomYouTubeConfig(
                isEnabled = o.optBoolean("isEnabled", true),
                clientId = o.optString("clientId").trim(),
                clientSecret = o.optString("clientSecret").trim(),
                refreshToken = o.optString("refreshToken").trim(),
                channelId = o.optString("channelId").trim(),
                channelTitle = o.optString("channelTitle").trim(),
                restrictToAllowedTeachers = o.optBoolean("restrictToAllowedTeachers", false),
                allowedTeacherIds = ids,
                teacherSchedules = sched,
                defaultLessonDurationMinutes = o.optInt("defaultLessonDurationMinutes", 45).coerceIn(0, 180),
                teacherLessonDurations = durs,
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }
    }
}

data class ClassroomLiveViewer(
    val userId: String,
    val fullName: String,
    val joinedAt: Long = System.currentTimeMillis()
)

data class ClassroomLiveSession(
    val id: String,
    val schoolId: String,
    val teacherId: String,
    val teacherName: String,
    val subject: String,
    val gradeClass: String,
    val sectionName: String,
    val youtubeBroadcastId: String,
    val youtubeStreamId: String = "",
    val poolChannelId: String = "",
    val status: String = STATUS_LIVE,
    val startedAt: Long = System.currentTimeMillis(),
    val maxDurationMinutes: Int = 0,
    val endedAt: Long = 0L,
    val endedBy: String = "",
    val viewers: Map<String, ClassroomLiveViewer> = emptyMap()
) {
    val isLive: Boolean get() = status.equals(STATUS_LIVE, ignoreCase = true)
    val viewerCount: Int get() = viewers.size

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("schoolId", schoolId); put("teacherId", teacherId)
        put("teacherName", teacherName); put("subject", subject)
        put("gradeClass", gradeClass); put("sectionName", sectionName)
        put("youtubeBroadcastId", youtubeBroadcastId); put("youtubeStreamId", youtubeStreamId)
        put("poolChannelId", poolChannelId)
        put("status", status); put("startedAt", startedAt); put("maxDurationMinutes", maxDurationMinutes)
        put("endedAt", endedAt); put("endedBy", endedBy)
        put("viewers", JSONObject().apply {
            viewers.forEach { (uid, v) ->
                put(uid, JSONObject().put("userId", v.userId).put("fullName", v.fullName).put("joinedAt", v.joinedAt))
            }
        })
    }

    companion object {
        const val STATUS_LIVE = "LIVE"
        const val STATUS_ENDED = "ENDED"

        fun fromJson(fallbackId: String, json: JSONObject?): ClassroomLiveSession? {
            if (json == null) return null
            val bId = json.optString("youtubeBroadcastId").trim()
            if (bId.isEmpty()) return null
            val vMap = LinkedHashMap<String, ClassroomLiveViewer>()
            json.optJSONObject("viewers")?.let { vo ->
                val keys = vo.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val item = vo.optJSONObject(k) ?: continue
                    vMap[k] = ClassroomLiveViewer(item.optString("userId", k), item.optString("fullName", "ولي أمر"), item.optLong("joinedAt", 0L))
                }
            }
            return ClassroomLiveSession(
                id = json.optString("id").ifBlank { fallbackId },
                schoolId = json.optString("schoolId").trim(),
                teacherId = json.optString("teacherId").trim(),
                teacherName = json.optString("teacherName").trim(),
                subject = json.optString("subject").trim(),
                gradeClass = json.optString("gradeClass").trim(),
                sectionName = json.optString("sectionName").trim(),
                youtubeBroadcastId = bId,
                youtubeStreamId = json.optString("youtubeStreamId").trim(),
                poolChannelId = json.optString("poolChannelId").trim(),
                status = json.optString("status", STATUS_ENDED).trim(),
                startedAt = json.optLong("startedAt", 0L),
                maxDurationMinutes = json.optInt("maxDurationMinutes", 0).coerceIn(0, 180),
                endedAt = json.optLong("endedAt", 0L),
                endedBy = json.optString("endedBy").trim(),
                viewers = vMap
            )
        }
    }
}

object ClassroomLiveStore {
    const val GLOBAL_POOL_NODE = "global_live_broadcast_pool"
    private const val NODE_ROOT = "classroom_live"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observedSchoolId: String = ""
    private var pollingJob: Job? = null

    private val _poolConfig = MutableStateFlow(GlobalBroadcastPoolConfig())
    val poolConfig: StateFlow<GlobalBroadcastPoolConfig> = _poolConfig.asStateFlow()

    private val _config = MutableStateFlow(ClassroomYouTubeConfig())
    val config: StateFlow<ClassroomYouTubeConfig> = _config.asStateFlow()

    private val _sessions = MutableStateFlow<List<ClassroomLiveSession>>(emptyList())
    val sessions: StateFlow<List<ClassroomLiveSession>> = _sessions.asStateFlow()

    fun startObservingSchool(rawSchoolId: String) {
        val sid = sanitizeSchoolId(rawSchoolId)
        if (sid.isEmpty()) return
        if (observedSchoolId == sid && pollingJob?.isActive == true) return
        observedSchoolId = sid
        pollingJob?.cancel()
        pollingJob = scope.launch {
            while (isActive) {
                refreshNow(sid)
                delay(5000L)
            }
        }
    }

    fun stopObserving() { pollingJob?.cancel(); pollingJob = null; observedSchoolId = "" }

    suspend fun refreshNow(rawSchoolId: String = observedSchoolId) = withContext(Dispatchers.IO) {
        val sid = sanitizeSchoolId(rawSchoolId)
        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
        runCatching {
            val poolRaw = httpGet("$base/$GLOBAL_POOL_NODE.json")
            val poolObj = if (!poolRaw.isNullOrBlank() && poolRaw != "null") JSONObject(poolRaw) else null
            _poolConfig.value = GlobalBroadcastPoolConfig.fromJson(poolObj)
        }
        if (sid.isEmpty()) return@withContext
        runCatching {
            val raw = httpGet("$base/$NODE_ROOT/$sid.json")
            val root = if (!raw.isNullOrBlank() && raw != "null") JSONObject(raw) else null
            _config.value = ClassroomYouTubeConfig.fromJson(root?.optJSONObject("config"))
            val list = mutableListOf<ClassroomLiveSession>()
            root?.optJSONObject("sessions")?.let { so ->
                val keys = so.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    ClassroomLiveSession.fromJson(k, so.optJSONObject(k))?.let { list.add(it) }
                }
            }
            _sessions.value = list.sortedByDescending { it.startedAt }
        }
    }

    suspend fun saveConfig(rawSchoolId: String, newConfig: ClassroomYouTubeConfig): Boolean = withContext(Dispatchers.IO) {
        val sid = sanitizeSchoolId(rawSchoolId)
        if (sid.isEmpty()) return@withContext false
        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
        val toSave = newConfig.copy(updatedAt = System.currentTimeMillis())
        val ok = httpWrite("$base/$NODE_ROOT/$sid/config.json", "PATCH", toSave.toJson().toString())
        if (ok) _config.value = toSave
        ok
    }

    suspend fun startClassroomBroadcast(
        rawSchoolId: String, teacher: UserAccount, subject: String, gradeClass: String, sectionName: String
    ): Result<Pair<ClassroomLiveSession, String>> = withContext(Dispatchers.IO) {
        val sid = sanitizeSchoolId(rawSchoolId)
        refreshNow(sid)
        val cfg = _config.value
        val blockReason = getBroadcastBlockReason(cfg, teacher)
        if (blockReason != null) return@withContext Result.failure(IllegalStateException(blockReason))

        val todayIso = todayIsoDate()
        val pool = _poolConfig.value
        val candidates = if (pool.isGlobalEnabled && pool.activeConnectedChannels.isNotEmpty()) {
            pool.activeConnectedChannels.sortedBy { it.effectiveUsageFor(todayIso) }
        } else if (cfg.isConnected) {
            listOf(BroadcastPoolChannel("legacy", "School", cfg.clientId, cfg.clientSecret, cfg.refreshToken, cfg.channelId, cfg.channelTitle))
        } else {
            emptyList()
        }
        if (candidates.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("خدمة البث غير مفعّلة حالياً من الإدارة التقنية المركزية."))
        }

        val title = "${subject.trim()} - ${gradeClass.trim()} (${sectionName.trim()})"
        val desc = "بث دراسي مباشر خاص بالمدرسة - الأستاذ: ${teacher.fullName}"
        var lastErr: Throwable? = null
        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')

        for (ch in candidates) {
            val res = ClassroomYouTubeApi.createUnlistedLiveBroadcast(ch.clientId, ch.clientSecret, ch.refreshToken, title, desc)
            if (res.isSuccess) {
                val (bId, sId, rtmpUrl) = res.getOrThrow()
                if (ch.id != "legacy") {
                    val nextCount = ch.effectiveUsageFor(todayIso) + 1
                    val usageBody = JSONObject().put("dailyUsageCount", nextCount).put("dailyUsageDate", todayIso).toString()
                    httpWrite("$base/$GLOBAL_POOL_NODE/channels/${sanitizeKey(ch.id)}.json", "PATCH", usageBody)
                }
                val sessionId = "live_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
                val session = ClassroomLiveSession(
                    id = sessionId, schoolId = sid, teacherId = teacher.id, teacherName = teacher.fullName,
                    subject = subject.trim(), gradeClass = gradeClass.trim(), sectionName = sectionName.trim(),
                    youtubeBroadcastId = bId, youtubeStreamId = sId, poolChannelId = ch.id,
                    status = ClassroomLiveSession.STATUS_LIVE, startedAt = System.currentTimeMillis(), maxDurationMinutes = cfg.effectiveDurationMinutesFor(teacher)
                )
                httpWrite("$base/$NODE_ROOT/$sid/sessions/$sessionId.json", "PUT", session.toJson().toString())
                refreshNow(sid)
                return@withContext Result.success(session to rtmpUrl)
            } else {
                lastErr = res.exceptionOrNull()
            }
        }
        Result.failure(lastErr ?: IllegalStateException("تعذر بدء البث المباشر حالياً، يرجى المحاولة لاحقاً."))
    }

    suspend fun endClassroomBroadcast(rawSchoolId: String, session: ClassroomLiveSession, endedByName: String): Boolean =
        withContext(Dispatchers.IO) {
            val sid = sanitizeSchoolId(rawSchoolId)
            val ch = _poolConfig.value.channels.firstOrNull { it.id == session.poolChannelId && it.isConnected }
                ?: _poolConfig.value.activeConnectedChannels.firstOrNull()
            if (ch != null) {
                ClassroomYouTubeApi.completeLiveBroadcast(ch.clientId, ch.clientSecret, ch.refreshToken, session.youtubeBroadcastId)
            } else if (_config.value.isConnected) {
                val c = _config.value
                ClassroomYouTubeApi.completeLiveBroadcast(c.clientId, c.clientSecret, c.refreshToken, session.youtubeBroadcastId)
            }
            val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
            val patch = JSONObject()
                .put("status", ClassroomLiveSession.STATUS_ENDED)
                .put("endedAt", System.currentTimeMillis())
                .put("endedBy", endedByName)
                .toString()
            val ok = httpWrite("$base/$NODE_ROOT/$sid/sessions/${sanitizeKey(session.id)}.json", "PATCH", patch)
            refreshNow(sid)
            ok
        }

    suspend fun joinAsViewer(rawSchoolId: String, sessionId: String, user: UserAccount) = withContext(Dispatchers.IO) {
        val sid = sanitizeSchoolId(rawSchoolId); if (sid.isEmpty()) return@withContext
        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
        val body = JSONObject().put("userId", user.id).put("fullName", user.fullName).put("joinedAt", System.currentTimeMillis()).toString()
        httpWrite("$base/$NODE_ROOT/$sid/sessions/${sanitizeKey(sessionId)}/viewers/${sanitizeKey(user.id)}.json", "PUT", body)
    }

    suspend fun leaveAsViewer(rawSchoolId: String, sessionId: String, userId: String) = withContext(Dispatchers.IO) {
        val sid = sanitizeSchoolId(rawSchoolId); if (sid.isEmpty()) return@withContext
        val base = FirebaseConfigConstants.DATABASE_URL.trimEnd('/')
        httpDelete("$base/$NODE_ROOT/$sid/sessions/${sanitizeKey(sessionId)}/viewers/${sanitizeKey(userId)}.json")
    }

    fun getBroadcastBlockReason(config: ClassroomYouTubeConfig, user: UserAccount?): String? {
        if (user == null) return "يرجى تسجيل الدخول أولاً."
        if (user.role == UserRole.ADMIN) return null
        if (user.role != UserRole.TEACHER) return "البث المباشر متاح للإدارة والكادر التدريسي فقط."
        if (!config.isEnabled) return "ميزة البث المباشر متوقفة حالياً من إدارة المدرسة."
        if (config.restrictToAllowedTeachers && !config.allowedTeacherIds.contains(user.id)) {
            return "البث محصور بالأساتذة المخوّلين من مدير المدرسة."
        }

        return null
    }

    fun canTeacherBroadcast(config: ClassroomYouTubeConfig, user: UserAccount?): Boolean =
        getBroadcastBlockReason(config, user) == null

    private fun isWithinWindow(w: TeacherBroadcastWindow): Boolean {
        val s = parseMinutes(w.startTime) ?: return true
        val e = parseMinutes(w.endTime) ?: return true
        val cal = Calendar.getInstance()
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (s <= e) now in s..e else (now >= s || now <= e)
    }

    private fun parseMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }

    fun canUserViewSession(session: ClassroomLiveSession, user: UserAccount?, students: List<StudentRecord>): Boolean {
        if (user == null) return false
        if (user.role == UserRole.ADMIN || user.role == UserRole.TEACHER) return true
        val sCls = normalizeAr(session.gradeClass); val sSec = normalizeAr(session.sectionName)
        val matched = students.filter {
            it.id == user.linkedStudentId ||
                it.parentUsername.equals(user.username, true) ||
                it.studentUsername.equals(user.username, true)
        }
        if (matched.isNotEmpty()) {
            return matched.any { normalizeAr(it.gradeClass) == sCls && (sSec.isEmpty() || normalizeAr(it.sectionName) == sSec) }
        }
        return normalizeAr(user.gradeClass) == sCls && (sSec.isEmpty() || normalizeAr(user.sectionName) == sSec)
    }

    private fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun normalizeAr(raw: String): String = raw.trim().lowercase(Locale.ROOT)
    private fun sanitizeSchoolId(raw: String): String = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
    private fun sanitizeKey(raw: String): String = raw.trim().replace(Regex("[.#$\\[\\]/]"), "_")

    private fun httpGet(url: String): String? = runCatching {
        val c = (URL(url).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply { connectTimeout = 8000; readTimeout = 8000 }
        try { if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null } finally { c.disconnect() }
    }.getOrNull()

    private fun httpWrite(url: String, method: String, body: String): Boolean = runCatching {
        val c = (URL(url).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
            requestMethod = if (method == "PATCH") "POST" else method
            if (method == "PATCH") setRequestProperty("X-HTTP-Method-Override", "PATCH")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            doOutput = true; connectTimeout = 8000; readTimeout = 8000
        }
        try { OutputStreamWriter(c.outputStream, Charsets.UTF_8).use { it.write(body) }; c.responseCode in 200..299 } finally { c.disconnect() }
    }.getOrDefault(false)

    private fun httpDelete(url: String): Boolean = runCatching {
        val c = (URL(url).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply { requestMethod = "DELETE"; connectTimeout = 8000; readTimeout = 8000 }
        try { c.responseCode in 200..299 } finally { c.disconnect() }
    }.getOrDefault(false)
}
