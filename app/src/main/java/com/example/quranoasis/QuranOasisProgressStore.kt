package com.example.quranoasis

import android.content.Context
import com.example.mathoasis.MathOasisAudioAndProgressEngine
import com.example.reading.ReadingAudioAndProgressEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * حالة تقدّم الطالب في «واحة القرآن الكريم والآداب اليومية».
 */
data class QuranOasisProgressState(
    val memorizedSurahs: Set<String> = emptySet(),
    val surahStars: Map<Int, Int> = emptyMap(),
    val masteredDuas: Set<String> = emptySet(),
    val completedManners: Set<String> = emptySet(),
    val awardedRewardKeys: Set<String> = emptySet(),
    val quranStars: Int = 0,
    val updatedAt: Long = 0L
) {
    val totalStars: Int get() = quranStars.coerceAtLeast(0)

    fun starsForSurah(surahNumber: Int): Int =
        (surahStars[surahNumber] ?: if ("surah_$surahNumber" in memorizedSurahs) 1 else 0).coerceIn(0, 3)

    fun isSurahMemorized(surahNumber: Int): Boolean =
        starsForSurah(surahNumber) > 0 || "surah_$surahNumber" in memorizedSurahs

    val memorizedSurahsCount: Int
        get() = (memorizedSurahs + surahStars.filterValues { it > 0 }.keys.map { "surah_$it" })
            .size
            .coerceIn(0, QuranOasisProgressStore.TOTAL_SURAHS)
    val masteredDuasCount: Int get() = masteredDuas.size.coerceIn(0, QuranOasisProgressStore.TOTAL_DUAS)
    val completedMannersCount: Int get() = completedManners.size.coerceIn(0, QuranOasisProgressStore.TOTAL_MANNERS)

    val surahsProgress: Float
        get() = (memorizedSurahsCount.toFloat() / QuranOasisProgressStore.TOTAL_SURAHS.toFloat()).coerceIn(0f, 1f)

    val duasProgress: Float
        get() = (masteredDuasCount.toFloat() / QuranOasisProgressStore.TOTAL_DUAS.toFloat()).coerceIn(0f, 1f)

    val mannersProgress: Float
        get() = (completedMannersCount.toFloat() / QuranOasisProgressStore.TOTAL_MANNERS.toFloat()).coerceIn(0f, 1f)

    val overallProgress: Float
        get() {
            val done = memorizedSurahsCount + masteredDuasCount + completedMannersCount
            val total = QuranOasisProgressStore.TOTAL_SURAHS +
                QuranOasisProgressStore.TOTAL_DUAS +
                QuranOasisProgressStore.TOTAL_MANNERS
            return (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    val hafizCrownRankTitle: String
        get() = when {
            quranStars >= 80 -> "تاج الحافظ المتميّز"
            quranStars >= 45 -> "نجم التلاوة والآداب"
            quranStars >= 20 -> "رفيق الآيات الكريمة"
            quranStars >= 5 -> "برعم القرآن الكريم"
            else -> "بداية النور المباركة"
        }
}

/**
 * إعدادات الصوت والاهتزاز الخاصة بواحة القرآن الكريم.
 */
data class QuranOasisAudioSettings(
    val recitationVoiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.94f,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

/**
 * ملخص رصيد نجوم الطالب الموحّد عبر الواحات الثلاث (القراءة + الرياضيات + القرآن).
 */
data class UnifiedOasisStarsSummary(
    val readingStars: Int,
    val mathStars: Int,
    val quranStars: Int
) {
    val totalPlatformStars: Int
        get() = (readingStars + mathStars + quranStars).coerceAtLeast(0)
}

/**
 * نظام حفظ التقدّم والنجوم الموحّد لواحة القرآن الكريم والآداب اليومية:
 * - يحفظ محلياً في SharedPreferences بنفس أسلوب واحة الرياضيات (عدد السور المحفوظة، الأدعية المتقَنة، المواقف المنجزة، وإجمالي النجوم).
 * - يزامن السجل سحابياً مع العقدة المعزولة quran_progress ويُدرج النجوم المكتسبة تلقائياً في سجل الطالب العام
 *   لتظهر فوراً إلى جانب القراءة والرياضيات في دوري «أبطال الصف» دون المساس بملفات واحة القراءة أو الرياضيات.
 */
object QuranOasisProgressStore {
    const val TOTAL_SURAHS = 16
    const val TOTAL_DUAS = 12
    const val TOTAL_MANNERS = 10

    private const val PREFS_NAME = "quran_oasis_progress_prefs"
    private const val AUDIO_SETTINGS_PREFS = "quran_oasis_audio_settings_prefs"
    private const val BASE_RTDB_URL = "https://madrasati-app-d51dd-default-rtdb.firebaseio.com"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _progressRevision = MutableStateFlow(0L)
    val progressRevision: StateFlow<Long> = _progressRevision.asStateFlow()

    private fun sanitize(raw: String, fallback: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { fallback }

    private fun prefsKey(schoolCode: String, studentId: String): String =
        "quran_${sanitize(schoolCode, "default_school")}_${sanitize(studentId, "guest")}"

    private fun buildQuranSyncUrl(schoolCode: String, studentId: String): String? = runCatching {
        val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
        val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
        "$BASE_RTDB_URL/schools/$sCode/quran_progress/$sId.json"
    }.getOrNull()

    private fun buildReadingStudentUrl(schoolCode: String, studentId: String): String? = runCatching {
        val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
        val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
        "$BASE_RTDB_URL/schools/$sCode/reading_progress/$sId.json"
    }.getOrNull()

    fun loadProgress(context: Context, schoolCode: String, studentId: String): QuranOasisProgressState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(prefsKey(schoolCode, studentId), null) ?: return QuranOasisProgressState()
        return runCatching { parseProgressJson(raw) }.getOrDefault(QuranOasisProgressState())
    }

    fun saveProgress(
        context: Context,
        schoolCode: String,
        studentId: String,
        state: QuranOasisProgressState
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val payload = serializeProgressJson(state, schoolCode, studentId)
        prefs.edit().putString(prefsKey(schoolCode, studentId), payload).apply()
        _progressRevision.value = _progressRevision.value + 1L
    }

    fun loadCachedTotalStars(context: Context, schoolCode: String, studentId: String): Int =
        loadProgress(context, schoolCode, studentId).totalStars

    /**
     * يجمع رصيد الطالب الموحّد (القراءة + الرياضيات + القرآن) مع تجنّب الازدواج في الحساب.
     */
    fun getUnifiedStudentStars(
        context: Context,
        schoolCode: String,
        studentId: String
    ): UnifiedOasisStarsSummary {
        val readingState = ReadingAudioAndProgressEngine.loadCachedProgress(context, schoolCode, studentId)
        val mathStars = MathOasisAudioAndProgressEngine.loadCachedTotalStars(context, schoolCode, studentId)
        val quranStars = loadCachedTotalStars(context, schoolCode, studentId)

        // إذا كانت نجوم القرآن قد أُدمجت بالفعل ضمن مكافآت سجل القراءة لأبطال الصف، نتفادى الازدواج عند العرض
        val quranKeysAlreadyInReading = readingState.awardedRewardKeys.any { it.startsWith("quran_oasis_") }
        val adjustedReadingStars = if (quranKeysAlreadyInReading) {
            (readingState.totalStars - quranStars).coerceAtLeast(0)
        } else {
            readingState.totalStars
        }

        return UnifiedOasisStarsSummary(
            readingStars = adjustedReadingStars,
            mathStars = mathStars,
            quranStars = quranStars
        )
    }

    /**
     * منح نجوم فريدة في واحة القرآن (للسور، الأدعية، أو المواقف) وحفظها محلياً ومزامنتها سحابياً
     * مع ربطها التلقائي بدوري أبطال الصف.
     */
    fun awardUniqueProgress(
        context: Context,
        schoolCode: String,
        studentId: String,
        studentName: String,
        studentGrade: String,
        rewardKey: String,
        stars: Int,
        surahId: String? = null,
        duaId: String? = null,
        mannerId: String? = null,
        isStudentParticipant: Boolean = true
    ): Boolean {
        val cleanKey = rewardKey.trim()
        if (cleanKey.isEmpty()) return false

        val current = loadProgress(context, schoolCode, studentId)
        val alreadyAwarded = cleanKey in current.awardedRewardKeys
        val delta = if (alreadyAwarded) 0 else stars.coerceAtLeast(0)

        val nextState = current.copy(
            memorizedSurahs = if (!surahId.isNullOrBlank()) current.memorizedSurahs + surahId else current.memorizedSurahs,
            masteredDuas = if (!duaId.isNullOrBlank()) current.masteredDuas + duaId else current.masteredDuas,
            completedManners = if (!mannerId.isNullOrBlank()) current.completedManners + mannerId else current.completedManners,
            awardedRewardKeys = current.awardedRewardKeys + cleanKey,
            quranStars = current.quranStars + delta,
            updatedAt = System.currentTimeMillis()
        )

        saveProgress(context, schoolCode, studentId, nextState)

        if (isStudentParticipant) {
            val appCtx = context.applicationContext
            syncScope.launch {
                pushQuranProgressToCloudBlocking(
                    context = appCtx,
                    state = nextState,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade,
                    newlyAwardedKey = if (delta > 0) "quran_oasis_$cleanKey" else null,
                    newlyAwardedDelta = delta
                )
            }
        }
        return delta > 0
    }

    /**
     * يحفظ مستوى إتقان الطالب لسورة محدّدة (1 إلى 3 نجوم) محلياً وسحابياً
     * ويُضيف الفارق الحقيقي للنجوم تلقائياً إلى رصيد الطالب الموحّد في «أبطال الصف».
     * @return عدد النجوم الجديدة المضافة فعلياً في هذه المحاولة (0 إذا كان الطالب قد حصل على نفس العدد أو أكثر سابقاً).
     */
    fun recordSurahMastery(
        context: Context,
        schoolCode: String,
        studentId: String,
        studentName: String,
        studentGrade: String,
        surahNumber: Int,
        earnedStars: Int,
        isStudentParticipant: Boolean = true
    ): Int {
        val clampedStars = earnedStars.coerceIn(1, 3)
        val current = loadProgress(context, schoolCode, studentId)
        val prevStars = current.starsForSurah(surahNumber)
        val bestStars = maxOf(prevStars, clampedStars)
        val delta = (bestStars - prevStars).coerceAtLeast(0)
        val surahId = "surah_$surahNumber"
        val rewardKey = "surah_${surahNumber}_stars_${bestStars}"

        val updatedMap = current.surahStars.toMutableMap().apply {
            put(surahNumber, bestStars)
        }

        val nextState = current.copy(
            memorizedSurahs = current.memorizedSurahs + surahId,
            surahStars = updatedMap,
            awardedRewardKeys = if (delta > 0) current.awardedRewardKeys + rewardKey else current.awardedRewardKeys,
            quranStars = current.quranStars + delta,
            updatedAt = System.currentTimeMillis()
        )

        saveProgress(context, schoolCode, studentId, nextState)

        if (isStudentParticipant) {
            val appCtx = context.applicationContext
            syncScope.launch {
                pushQuranProgressToCloudBlocking(
                    context = appCtx,
                    state = nextState,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade,
                    newlyAwardedKey = if (delta > 0) "quran_oasis_$rewardKey" else null,
                    newlyAwardedDelta = delta
                )
            }
        }
        return delta
    }

    suspend fun refreshFromCloudIfAvailable(
        context: Context,
        schoolCode: String,
        studentId: String
    ): QuranOasisProgressState = withContext(Dispatchers.IO) {
        val local = loadProgress(context, schoolCode, studentId)
        val remote = fetchProgressFromCloudBlocking(schoolCode, studentId)
        if (remote != null) {
            val merged = mergeProgress(local, remote)
            if (merged != local) {
                saveProgress(context, schoolCode, studentId, merged)
            }
            merged
        } else {
            local
        }
    }

    private fun parseProgressJson(raw: String): QuranOasisProgressState {
        val obj = JSONObject(raw)
        fun readSet(key: String): Set<String> {
            val arr = obj.optJSONArray(key) ?: return emptySet()
            val out = LinkedHashSet<String>()
            for (i in 0 until arr.length()) {
                val v = arr.optString(i, "").trim()
                if (v.isNotEmpty()) out.add(v)
            }
            return out
        }
        val starsMap = LinkedHashMap<Int, Int>()
        obj.optJSONObject("surahStars")?.let { sObj ->
            val keys = sObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val num = k.toIntOrNull()
                if (num != null) {
                    val v = sObj.optInt(k, 0).coerceIn(0, 3)
                    if (v > 0) starsMap[num] = v
                }
            }
        }
        val stars = maxOf(obj.optInt("quranStars", 0), obj.optInt("totalStars", 0)).coerceAtLeast(0)
        return QuranOasisProgressState(
            memorizedSurahs = readSet("memorizedSurahs"),
            surahStars = starsMap,
            masteredDuas = readSet("masteredDuas"),
            completedManners = readSet("completedManners"),
            awardedRewardKeys = readSet("awardedRewardKeys"),
            quranStars = stars,
            updatedAt = maxOf(obj.optLong("updatedAt", 0L), obj.optLong("lastUpdated", 0L))
        )
    }

    private fun serializeProgressJson(
        state: QuranOasisProgressState,
        schoolCode: String,
        studentId: String,
        studentName: String = "",
        studentGrade: String = ""
    ): String {
        val obj = JSONObject().apply {
            put("schoolCode", schoolCode)
            put("studentId", studentId)
            put("isStudent", true)
            put("accountRole", "STUDENT")
            if (studentName.isNotBlank()) put("studentName", studentName)
            if (studentGrade.isNotBlank()) {
                put("grade", ReadingAudioAndProgressEngine.normalizePrimaryGrade(studentGrade))
            }
            put("quranStars", state.totalStars)
            put("totalStars", state.totalStars)
            put("memorizedSurahsCount", state.memorizedSurahsCount)
            put("masteredDuasCount", state.masteredDuasCount)
            put("completedMannersCount", state.completedMannersCount)
            put("memorizedSurahs", JSONArray().apply { state.memorizedSurahs.sorted().forEach { put(it) } })
            put("surahStars", JSONObject().apply {
                state.surahStars.forEach { (surahNum, count) ->
                    if (count > 0) put(surahNum.toString(), count.coerceIn(1, 3))
                }
            })
            put("masteredDuas", JSONArray().apply { state.masteredDuas.sorted().forEach { put(it) } })
            put("completedManners", JSONArray().apply { state.completedManners.sorted().forEach { put(it) } })
            put("awardedRewardKeys", JSONArray().apply { state.awardedRewardKeys.sorted().forEach { put(it) } })
            put("updatedAt", state.updatedAt)
            put("lastUpdated", state.updatedAt)
        }
        return obj.toString()
    }

    private fun mergeProgress(
        local: QuranOasisProgressState,
        remote: QuranOasisProgressState
    ): QuranOasisProgressState {
        val mergedStars = LinkedHashMap<Int, Int>(local.surahStars)
        remote.surahStars.forEach { (k, v) ->
            mergedStars[k] = maxOf(mergedStars[k] ?: 0, v.coerceIn(0, 3))
        }
        return QuranOasisProgressState(
            memorizedSurahs = local.memorizedSurahs + remote.memorizedSurahs,
            surahStars = mergedStars,
            masteredDuas = local.masteredDuas + remote.masteredDuas,
            completedManners = local.completedManners + remote.completedManners,
            awardedRewardKeys = local.awardedRewardKeys + remote.awardedRewardKeys,
            quranStars = maxOf(local.quranStars, remote.quranStars),
            updatedAt = maxOf(local.updatedAt, remote.updatedAt)
        )
    }

    private fun fetchProgressFromCloudBlocking(
        schoolCode: String,
        studentId: String
    ): QuranOasisProgressState? {
        val endpoint = buildQuranSyncUrl(schoolCode, studentId) ?: return null
        return runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            try {
                if (conn.responseCode in 200..299) {
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    if (raw.isNotBlank() && raw.trim() != "null") parseProgressJson(raw) else null
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun pushQuranProgressToCloudBlocking(
        context: Context,
        state: QuranOasisProgressState,
        schoolCode: String,
        studentId: String,
        studentName: String,
        studentGrade: String,
        newlyAwardedKey: String?,
        newlyAwardedDelta: Int
    ) {
        // 1) حفظ سجل واحة القرآن الكامل في العقدة المعزولة quran_progress
        buildQuranSyncUrl(schoolCode, studentId)?.let { endpoint ->
            runCatching {
                val payload = serializeProgressJson(
                    state = state,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade
                )
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"
                    connectTimeout = 5500
                    readTimeout = 5500
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(payload)
                        writer.flush()
                    }
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
            }
        }

        // 2) مزامنة النجوم تلقائياً في السجل العام للطالب ليظهر مع القراءة والرياضيات في «أبطال الصف»
        val readingStudentUrl = buildReadingStudentUrl(schoolCode, studentId) ?: return
        runCatching {
            var existingObj: JSONObject? = null
            val checkConn = (URL(readingStudentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
            }
            try {
                if (checkConn.responseCode in 200..299) {
                    val raw = checkConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                    if (raw.startsWith("{") && raw != "null") {
                        existingObj = JSONObject(raw)
                    }
                }
            } finally {
                checkConn.disconnect()
            }

            val targetObj = existingObj ?: JSONObject().apply {
                put("schoolCode", schoolCode)
                put("studentId", studentId)
                put("isStudent", true)
                put("accountRole", "STUDENT")
                if (studentName.isNotBlank()) put("studentName", studentName)
                if (studentGrade.isNotBlank()) {
                    put("grade", ReadingAudioAndProgressEngine.normalizePrimaryGrade(studentGrade))
                }
                put("totalStars", 0)
                put("completedLessons", 0)
                put("bonusStars", 0)
                put("mathStars", MathOasisAudioAndProgressEngine.loadCachedTotalStars(context, schoolCode, studentId))
            }

            targetObj.put("quranStars", state.totalStars)
            if (newlyAwardedKey != null && newlyAwardedDelta > 0) {
                val keysArr = targetObj.optJSONArray("awardedRewardKeys") ?: JSONArray()
                var alreadyPresent = false
                for (i in 0 until keysArr.length()) {
                    if (keysArr.optString(i, "") == newlyAwardedKey) {
                        alreadyPresent = true
                        break
                    }
                }
                if (!alreadyPresent) {
                    keysArr.put(newlyAwardedKey)
                    targetObj.put("awardedRewardKeys", keysArr)
                    val prevBonus = targetObj.optInt("bonusStars", 0).coerceAtLeast(0)
                    val prevTotal = targetObj.optInt("totalStars", 0).coerceAtLeast(0)
                    targetObj.put("bonusStars", prevBonus + newlyAwardedDelta)
                    targetObj.put("totalStars", prevTotal + newlyAwardedDelta)
                }
            }
            targetObj.put("updatedAt", state.updatedAt)
            targetObj.put("lastUpdated", state.updatedAt)

            val putConn = (URL(readingStudentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = 5500
                readTimeout = 5500
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                OutputStreamWriter(putConn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(targetObj.toString())
                    writer.flush()
                }
                putConn.responseCode
            } finally {
                putConn.disconnect()
            }
        }
    }

    fun loadAudioSettings(context: Context): QuranOasisAudioSettings {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE)
        return QuranOasisAudioSettings(
            recitationVoiceEnabled = prefs.getBoolean("recitation_voice_enabled", true),
            voiceVolume = prefs.getFloat("voice_volume", 0.94f).coerceIn(0f, 1f),
            sfxEnabled = prefs.getBoolean("sfx_enabled", true),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true)
        )
    }

    fun saveAudioSettings(context: Context, settings: QuranOasisAudioSettings) {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("recitation_voice_enabled", settings.recitationVoiceEnabled)
            .putFloat("voice_volume", settings.voiceVolume.coerceIn(0f, 1f))
            .putBoolean("sfx_enabled", settings.sfxEnabled)
            .putBoolean("haptics_enabled", settings.hapticsEnabled)
            .apply()
    }
}
