package com.example.livebroadcast

import com.example.model.FirebaseConfigConstants
import com.example.model.StudentRecord
import com.example.model.UserAccount
import com.example.model.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

const val DEFAULT_YT_CLIENT_ID = ""
const val DEFAULT_YT_CLIENT_SECRET = ""

data class ClassroomYouTubeConfig(
    val isEnabled: Boolean = false,
    val clientId: String = DEFAULT_YT_CLIENT_ID,
    val clientSecret: String = DEFAULT_YT_CLIENT_SECRET,
    val refreshToken: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val restrictToAllowedTeachers: Boolean = false,
    val allowedTeacherIds: List<String> = emptyList(),
    val updatedAt: Long = 0L
) {
    val isConnected: Boolean
        get() = clientId.isNotBlank() && clientSecret.isNotBlank() && refreshToken.isNotBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("isEnabled", isEnabled)
        put("clientId", clientId)
        put("clientSecret", clientSecret)
        put("refreshToken", refreshToken)
        put("channelId", channelId)
        put("channelTitle", channelTitle)
        put("restrictToAllowedTeachers", restrictToAllowedTeachers)
        put("allowedTeacherIds", JSONArray(allowedTeacherIds))
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(json: JSONObject?): ClassroomYouTubeConfig {
            if (json == null) return ClassroomYouTubeConfig()
            val arr = json.optJSONArray("allowedTeacherIds")
            val teachers = buildList {
                if (arr != null) for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
                }
            }
            return ClassroomYouTubeConfig(
                isEnabled = json.optBoolean("isEnabled", false),
                clientId = json.optString("clientId").trim().ifBlank { DEFAULT_YT_CLIENT_ID },
                clientSecret = json.optString("clientSecret").trim().ifBlank { DEFAULT_YT_CLIENT_SECRET },
                refreshToken = json.optString("refreshToken").trim(),
                channelId = json.optString("channelId").trim(),
                channelTitle = json.optString("channelTitle").trim(),
                restrictToAllowedTeachers = json.optBoolean("restrictToAllowedTeachers", false),
                allowedTeacherIds = teachers,
                updatedAt = json.optLong("updatedAt", 0L)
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
    val status: String = STATUS_LIVE,
    val startedAt: Long = System.currentTimeMillis(),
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
        put("status", status); put("startedAt", startedAt)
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
                status = json.optString("status", STATUS_ENDED).trim(),
                startedAt = json.optLong("startedAt", 0L),
                endedAt = json.optLong("endedAt", 0L),
                endedBy = json.optString("endedBy").trim(),
                viewers = vMap
            )
        }
    }
}

object ClassroomLiveStore {
    private const val NODE_ROOT = "classroom_live"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observedSchoolId: String = ""
    private var pollingJob: Job? = null

    private val _config = MutableStateFlow(ClassroomYouTubeConfig())
    val config: StateFlow<ClassroomYouTubeConfig> = _config.asStateFlow()

    private val _sessions = MutableStateFlow<List<ClassroomLiveSession>>(emptyList())
    val sessions: StateFlow<List<ClassroomLiveSession>> = _sessions.asStateFlow()

    fun startObservingSchool(rawSchoolId: String) {
        val clean = sanitizeSchoolId(rawSchoolId)
        if (clean.isEmpty() || (clean == observedSchoolId && pollingJob?.isActive == true)) return
        observedSchoolId = clean
        pollingJob?.cancel()
        pollingJob = scope.launch {
            while (isActive) { refreshNow(clean); delay(6_000L) }
        }
    }

    fun stopObserving() { pollingJob?.cancel(); pollingJob = null; observedSchoolId = "" }

    suspend fun refreshNow(rawSchoolId: String = observedSchoolId) = withContext(Dispatchers.IO) {
        val clean = sanitizeSchoolId(rawSchoolId).ifEmpty { return@withContext }
        val raw = httpGet("${FirebaseConfigConstants.DATABASE_URL}/schools/$clean/$NODE_ROOT.json") ?: return@withContext
        if (raw == "null" || raw.isBlank()) { _config.value = ClassroomYouTubeConfig(); _sessions.value = emptyList(); return@withContext }
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext
        _config.value = ClassroomYouTubeConfig.fromJson(root.optJSONObject("config"))
        val list = mutableListOf<ClassroomLiveSession>()
        root.optJSONObject("sessions")?.let { so ->
            val keys = so.keys()
            while (keys.hasNext()) { val k = keys.next(); ClassroomLiveSession.fromJson(k, so.optJSONObject(k))?.let(list::add) }
        }
        _sessions.value = list.sortedByDescending { it.startedAt }
    }

    suspend fun saveConfig(rawSchoolId: String, newConfig: ClassroomYouTubeConfig): Boolean = withContext(Dispatchers.IO) {
        val clean = sanitizeSchoolId(rawSchoolId).ifEmpty { return@withContext false }
        val updated = newConfig.copy(updatedAt = System.currentTimeMillis())
        val ok = httpWrite("${FirebaseConfigConstants.DATABASE_URL}/schools/$clean/$NODE_ROOT/config.json", "PUT", updated.toJson().toString())
        if (ok) _config.value = updated
        ok
    }

    suspend fun startClassroomBroadcast(
        rawSchoolId: String, teacher: UserAccount, subject: String, gradeClass: String, sectionName: String
    ): Result<Pair<ClassroomLiveSession, String>> = withContext(Dispatchers.IO) {
        val clean = sanitizeSchoolId(rawSchoolId)
        if (clean.isEmpty()) return@withContext Result.failure(IllegalStateException("معرّف المدرسة غير متاح"))
        refreshNow(clean)
        val cfg = _config.value
        if (!cfg.isConnected) return@withContext Result.failure(IllegalStateException("قناة المدرسة على يوتيوب غير مربوطة بعد من قِبل المدير"))
        if (!canTeacherBroadcast(cfg, teacher)) return@withContext Result.failure(IllegalStateException("بث الفصل المباشر غير مفعّل لحسابك حالياً"))

        val cleanSub = subject.trim().ifBlank { "حصة دراسية" }
        val ytRes = ClassroomYouTubeApi.createUnlistedLiveBroadcast(
            cfg.clientId, cfg.clientSecret, cfg.refreshToken,
            "بث فصل: $cleanSub - ${gradeClass.trim()} (${sectionName.trim()})",
            "بث دراسي داخلي غير مدرج عبر مدرستي الذكية - الأستاذ: ${teacher.fullName}"
        )
        val bundle = ytRes.getOrElse { return@withContext Result.failure(it) }
        val sid = "cls_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val session = ClassroomLiveSession(sid, clean, teacher.id, teacher.fullName, cleanSub, gradeClass.trim(), sectionName.trim(), bundle.broadcastId, bundle.streamId)
        val saved = httpWrite("${FirebaseConfigConstants.DATABASE_URL}/schools/$clean/$NODE_ROOT/sessions/$sid.json", "PUT", session.toJson().toString())
        if (!saved) return@withContext Result.failure(IllegalStateException("تعذر نشر جلسة البث في السحابة"))
        _sessions.value = listOf(session) + _sessions.value.filterNot { it.id == session.id }
        Result.success(session to bundle.rtmpUrl)
    }

    suspend fun endClassroomBroadcast(rawSchoolId: String, session: ClassroomLiveSession, endedByName: String): Boolean =
        withContext(Dispatchers.IO) {
            val clean = sanitizeSchoolId(rawSchoolId).ifEmpty { return@withContext false }
            val now = System.currentTimeMillis()
            val patch = JSONObject().put("status", ClassroomLiveSession.STATUS_ENDED).put("endedAt", now).put("endedBy", endedByName)
            val ok = httpWrite("${FirebaseConfigConstants.DATABASE_URL}/schools/$clean/$NODE_ROOT/sessions/${session.id}.json", "PATCH", patch.toString())
            val cfg = _config.value
            if (cfg.isConnected && session.youtubeBroadcastId.isNotBlank()) {
                ClassroomYouTubeApi.completeLiveBroadcast(cfg.clientId, cfg.clientSecret, cfg.refreshToken, session.youtubeBroadcastId)
            }
            if (ok) _sessions.value = _sessions.value.map {
                if (it.id == session.id) it.copy(status = ClassroomLiveSession.STATUS_ENDED, endedAt = now, endedBy = endedByName) else it
            }
            ok
        }

    suspend fun joinAsViewer(rawSchoolId: String, sessionId: String, user: UserAccount) = withContext(Dispatchers.IO) {
        val clean = sanitizeSchoolId(rawSchoolId); val uid = sanitizeKey(user.id)
        if (clean.isEmpty() || sessionId.isBlank() || uid.isEmpty()) return@withContext
        val body = JSONObject().put("userId", user.id).put("fullName", user.fullName).put("joinedAt", System.currentTimeMillis())
        httpWrite("${FirebaseConfigConstants.DATABASE_URL}/schools/$clean/$NODE_ROOT/sessions/$sessionId/viewers/$uid.json", "PUT", body.toString())
    }

    suspend fun leaveAsViewer(rawSchoolId: String, sessionId: String, userId: String) = withContext(Dispatchers.IO) {
        val clean = sanitizeSchoolId(rawSchoolId); val uid = sanitizeKey(userId)
        if (clean.isEmpty() || sessionId.isBlank() || uid.isEmpty()) return@withContext
        httpDelete("${FirebaseConfigConstants.DATABASE_URL}/schools/$clean/$NODE_ROOT/sessions/$sessionId/viewers/$uid.json")
    }

    fun canTeacherBroadcast(config: ClassroomYouTubeConfig, user: UserAccount?): Boolean {
        if (user == null) return false
        if (user.role == UserRole.ADMIN) return config.isConnected
        if (user.role != UserRole.TEACHER || !config.isEnabled || !config.isConnected) return false
        return !config.restrictToAllowedTeachers || config.allowedTeacherIds.contains(user.id)
    }

    fun canUserViewSession(session: ClassroomLiveSession, user: UserAccount?, students: List<StudentRecord>): Boolean {
        if (user == null) return false
        return when (user.role) {
            UserRole.ADMIN -> true
            UserRole.TEACHER -> session.teacherId == user.id
            UserRole.PARENT -> {
                val tGrade = normalizeAr(session.gradeClass); val tSec = normalizeAr(session.sectionName)
                if (tGrade.isEmpty()) return false
                val linked = students.filter {
                    (user.linkedStudentId.isNotBlank() && it.id == user.linkedStudentId) ||
                        (user.username.isNotBlank() && it.parentUsername.equals(user.username, ignoreCase = true))
                }
                if (linked.isNotEmpty()) linked.any { normalizeAr(it.gradeClass) == tGrade && (tSec.isEmpty() || normalizeAr(it.sectionName) == tSec) }
                else normalizeAr(user.gradeClass) == tGrade && (tSec.isEmpty() || normalizeAr(user.sectionName) == tSec)
            }
            UserRole.STUDENT -> false
        }
    }

    private fun normalizeAr(raw: String): String = raw.trim().lowercase(Locale.ROOT)
        .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ة", "ه").replace("ى", "ي").replace(Regex("\\s+"), " ")
    private fun sanitizeSchoolId(raw: String): String = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
    private fun sanitizeKey(raw: String): String = raw.trim().replace(Regex("[.#$\\[\\]/]"), "_")

    private fun httpGet(url: String): String? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "GET"; connectTimeout = 10_000; readTimeout = 12_000 }
        return try { if (conn.responseCode in 200..299) conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() } else null }
        catch (_: Throwable) { null } finally { conn.disconnect() }
    }

    private fun httpWrite(url: String, method: String, body: String): Boolean {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 10_000; readTimeout = 15_000; doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return try { OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }; conn.responseCode in 200..299 }
        catch (_: Throwable) { false } finally { conn.disconnect() }
    }

    private fun httpDelete(url: String): Boolean {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "DELETE"; connectTimeout = 10_000; readTimeout = 10_000 }
        return try { conn.responseCode in 200..299 } catch (_: Throwable) { false } finally { conn.disconnect() }
    }
}
