package com.example.englishoasis

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.mathoasis.MathOasisAudioAndProgressEngine
import com.example.quranoasis.QuranOasisProgressStore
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
import java.util.Locale
import java.util.UUID

/**
 * محرّك النطق الإنكليزي الذكي (EnglishSpeechPlayer):
 * 1) يبحث أولاً عن ملف أوفلاين في assets/english_audio/<key>.mp3 إن وُجد.
 * 2) وإلا ينطق العبارة بوضوح عبر TextToSpeech مضبوط على Locale.US (مع fallback إلى Locale.UK / Locale.ENGLISH)
 *    بنبرة طفولية محبّبة (pitch = 1.08f) وبسرعتين: طبيعية (0.88f) وبطيئة للتعليم (0.62f).
 */
data class EnglishOasisProgressState(
    val masteredLetters: Set<String> = emptySet(),
    val masteredWords: Set<String> = emptySet(),
    val completedPhrases: Set<String> = emptySet(),
    val gamesPoints: Int = 0,
    val gamesStars: Int = 0,
    val balloonBestScore: Int = 0,
    val trainBestScore: Int = 0,
    val treasureBestScore: Int = 0,
    val completedGamesSessions: Int = 0,
    val dailyGameBonusDate: String = "",
    val dailyGameBonusCount: Int = 0,
    val englishStars: Int = 0,
    val awardedRewardKeys: Set<String> = emptySet(),
    val updatedAt: Long = 0L
) {
    val totalStars: Int get() = englishStars.coerceAtLeast(0)
    val masteredLettersCount: Int get() = masteredLetters.size.coerceIn(0, EnglishOasisProgressStore.TOTAL_LETTERS)
    val masteredWordsCount: Int get() = masteredWords.size.coerceIn(0, EnglishOasisProgressStore.TOTAL_WORDS)
    val completedPhrasesCount: Int get() = completedPhrases.size.coerceIn(0, EnglishOasisProgressStore.TOTAL_PHRASES)

    val completedDistinctGamesCount: Int
        get() = listOf(balloonBestScore, trainBestScore, treasureBestScore).count { it >= 3 }

    val totalGameBestScoreSum: Int
        get() = (balloonBestScore.coerceIn(0, 5) +
            trainBestScore.coerceIn(0, 5) +
            treasureBestScore.coerceIn(0, 5))

    val gamesMasteryBadgeTitle: String
        get() = when {
            balloonBestScore >= 5 && trainBestScore >= 5 && treasureBestScore >= 5 -> "بطل ساحة الألعاب"
            totalGameBestScoreSum >= 10 -> "نجم الألعاب المتألّق"
            completedDistinctGamesCount >= 1 -> "مغامر الألعاب"
            else -> "جاهز للتحدّي"
        }

    fun bestScoreForGame(gameId: String): Int = when (gameId) {
        EnglishOasisProgressStore.GAME_BALLOON -> balloonBestScore.coerceIn(0, 5)
        EnglishOasisProgressStore.GAME_TRAIN -> trainBestScore.coerceIn(0, 5)
        EnglishOasisProgressStore.GAME_TREASURE -> treasureBestScore.coerceIn(0, 5)
        else -> 0
    }

    val lettersProgress: Float
        get() = (masteredLettersCount.toFloat() / EnglishOasisProgressStore.TOTAL_LETTERS.toFloat()).coerceIn(0f, 1f)

    val wordsProgress: Float
        get() = (masteredWordsCount.toFloat() / EnglishOasisProgressStore.TOTAL_WORDS.toFloat()).coerceIn(0f, 1f)

    val phrasesProgress: Float
        get() = (completedPhrasesCount.toFloat() / EnglishOasisProgressStore.TOTAL_PHRASES.toFloat()).coerceIn(0f, 1f)

    val overallProgress: Float
        get() {
            val done = masteredLettersCount + masteredWordsCount + completedPhrasesCount
            val total = EnglishOasisProgressStore.TOTAL_LETTERS +
                EnglishOasisProgressStore.TOTAL_WORDS +
                EnglishOasisProgressStore.TOTAL_PHRASES
            return (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    /**
     * ألقاب التقدّم المعتمدة في واحة تعلّم الإنكليزية:
     * مستكشف الحروف ← نجم الكلمات ← بطل الإنكليزية
     */
    val explorerRankTitle: String
        get() = when {
            englishStars >= 40 -> "بطل الإنكليزية"
            englishStars >= 15 -> "نجم الكلمات"
            else -> "مستكشف الحروف"
        }
}

/**
 * نتيجة حفظ جلسة لعبة في ساحة الألعاب التفاعلية.
 */
data class GameSessionAwardResult(
    val starsAwarded: Int,
    val isNewBest: Boolean,
    val bestScore: Int,
    val totalGameStars: Int,
    val reachedDailyPracticeCap: Boolean
)

/**
 * ملخص نجوم الطالب الموحّد عبر الواحات الأربع (القراءة + الرياضيات + القرآن + الإنكليزية).
 */
data class UnifiedFourOasesStarsSummary(
    val readingStars: Int,
    val mathStars: Int,
    val quranStars: Int,
    val englishStars: Int
) {
    val totalPlatformStars: Int
        get() = (readingStars + mathStars + quranStars + englishStars).coerceAtLeast(0)
}

/**
 * مخزن تقدّم ونجوم «واحة تعلّم الإنكليزية» (محلياً في SharedPreferences وسحابياً لدمجها في دوري أبطال الصف).
 */
object EnglishOasisProgressStore {
    const val TOTAL_LETTERS = 26
    const val TOTAL_WORDS = 32
    const val TOTAL_PHRASES = 10
    const val TOTAL_GAMES = 3

    const val GAME_BALLOON = "balloon_pop"
    const val GAME_TRAIN = "word_train"
    const val GAME_TREASURE = "treasure_boxes"
    private const val MAX_DAILY_ENCOURAGEMENT_GAME_STARS = 3

    const val PREFS_NAME = "english_oasis_progress_prefs"
    private const val AUDIO_SETTINGS_PREFS = "english_oasis_audio_settings_prefs"
    private const val BASE_RTDB_URL = "https://madrasati-app-d51dd-default-rtdb.firebaseio.com"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _progressRevision = MutableStateFlow(0L)
    val progressRevision: StateFlow<Long> = _progressRevision.asStateFlow()

    private fun sanitize(raw: String, fallback: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { fallback }

    private fun prefsKey(schoolCode: String, studentId: String): String =
        "english_${sanitize(schoolCode, "default_school")}_${sanitize(studentId, "guest")}"

    private fun buildEnglishSyncUrl(schoolCode: String, studentId: String): String? = runCatching {
        val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
        val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
        "$BASE_RTDB_URL/schools/$sCode/english_progress/$sId.json"
    }.getOrNull()

    private fun buildReadingStudentUrl(schoolCode: String, studentId: String): String? = runCatching {
        val sCode = URLEncoder.encode(sanitize(schoolCode, "default_school"), "UTF-8")
        val sId = URLEncoder.encode(sanitize(studentId, "guest"), "UTF-8")
        "$BASE_RTDB_URL/schools/$sCode/reading_progress/$sId.json"
    }.getOrNull()

    fun loadProgress(context: Context, schoolCode: String, studentId: String): EnglishOasisProgressState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(prefsKey(schoolCode, studentId), null) ?: return EnglishOasisProgressState()
        return runCatching { parseProgressJson(raw) }.getOrDefault(EnglishOasisProgressState())
    }

    fun saveProgress(
        context: Context,
        schoolCode: String,
        studentId: String,
        state: EnglishOasisProgressState
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val payload = serializeProgressJson(state, schoolCode, studentId)
        prefs.edit().putString(prefsKey(schoolCode, studentId), payload).apply()
        _progressRevision.value = _progressRevision.value + 1L
    }

    fun loadCachedTotalStars(context: Context, schoolCode: String, studentId: String): Int =
        loadProgress(context, schoolCode, studentId).totalStars

    /**
     * يحسب مجموع نجوم الطالب الموحّد عبر الواحات الأربع (القراءة + الرياضيات + القرآن + الإنكليزية) بدون ازدواج.
     */
    fun getUnifiedFourOasesStars(
        context: Context,
        schoolCode: String,
        studentId: String
    ): UnifiedFourOasesStarsSummary {
        val threeOases = QuranOasisProgressStore.getUnifiedStudentStars(context, schoolCode, studentId)
        val englishStars = loadCachedTotalStars(context, schoolCode, studentId)
        return UnifiedFourOasesStarsSummary(
            readingStars = threeOases.readingStars,
            mathStars = threeOases.mathStars,
            quranStars = threeOases.quranStars,
            englishStars = englishStars
        )
    }

    fun awardUniqueProgress(
        context: Context,
        schoolCode: String,
        studentId: String,
        studentName: String,
        studentGrade: String,
        rewardKey: String,
        stars: Int,
        letterId: String? = null,
        wordId: String? = null,
        phraseId: String? = null,
        addedGamePoints: Int = 0,
        isStudentParticipant: Boolean = true
    ): Boolean {
        val cleanKey = rewardKey.trim()
        if (cleanKey.isEmpty()) return false

        val current = loadProgress(context, schoolCode, studentId)
        val alreadyAwarded = cleanKey in current.awardedRewardKeys
        val starDelta = if (alreadyAwarded) 0 else stars.coerceAtLeast(0)

        val nextState = current.copy(
            masteredLetters = if (!letterId.isNullOrBlank()) current.masteredLetters + letterId else current.masteredLetters,
            masteredWords = if (!wordId.isNullOrBlank()) current.masteredWords + wordId else current.masteredWords,
            completedPhrases = if (!phraseId.isNullOrBlank()) current.completedPhrases + phraseId else current.completedPhrases,
            gamesPoints = current.gamesPoints + addedGamePoints.coerceAtLeast(0),
            awardedRewardKeys = current.awardedRewardKeys + cleanKey,
            englishStars = current.englishStars + starDelta,
            updatedAt = System.currentTimeMillis()
        )
        saveProgress(context, schoolCode, studentId, nextState)

        if (isStudentParticipant) {
            val appCtx = context.applicationContext
            syncScope.launch {
                pushEnglishProgressToCloudBlocking(
                    context = appCtx,
                    state = nextState,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade
                )
            }
        }
        return starDelta > 0
    }

    /**
     * يسجّل نتيجة جلسة من 5 جولات في إحدى الألعاب التفاعلية الثلاث مع احتساب عادل للنجوم:
     * - يمنح نجمة عن كل نقطة تحسين في أفضل نتيجة شخصية للعبة (حتى 5 نجوم لكل لعبة).
     * - يمنح نجمة إضافية مميّزة لمرة واحدة عند تحقيق الدرجة الكاملة (5 من 5) في اللعبة.
     * - عند إعادة اللعب بنجاح (3 من 5 فأكثر) دون كسر الرقم القياسي، يمنح نجمة تشجيعية بحد أقصى 3 نجوم يومياً.
     */
    fun recordGameSessionResult(
        context: Context,
        schoolCode: String,
        studentId: String,
        studentName: String,
        studentGrade: String,
        gameId: String,
        score: Int,
        maxScore: Int = 5,
        isStudentParticipant: Boolean = true
    ): GameSessionAwardResult {
        val clampedScore = score.coerceIn(0, maxScore)
        val current = loadProgress(context, schoolCode, studentId)
        val previousBest = current.bestScoreForGame(gameId)
        val isNewBest = clampedScore > previousBest
        val improvementDelta = (clampedScore - previousBest).coerceAtLeast(0)
        val newBest = maxOf(previousBest, clampedScore)

        val perfectKey = "game_perfect_$gameId"
        val earnedPerfectBonus = clampedScore >= maxScore && perfectKey !in current.awardedRewardKeys
        val perfectBonusStars = if (earnedPerfectBonus) 1 else 0

        val todayKey = currentDayKey()
        val existingTodayBonus = if (current.dailyGameBonusDate == todayKey) current.dailyGameBonusCount else 0
        var nextTodayBonus = existingTodayBonus
        var encouragementStar = 0
        var reachedDailyCap = false

        if (improvementDelta == 0 && perfectBonusStars == 0 && clampedScore >= 3) {
            if (existingTodayBonus < MAX_DAILY_ENCOURAGEMENT_GAME_STARS) {
                encouragementStar = 1
                nextTodayBonus = existingTodayBonus + 1
            } else {
                reachedDailyCap = true
            }
        }

        val totalStarsAwarded = improvementDelta + perfectBonusStars + encouragementStar
        val nextKeys = if (earnedPerfectBonus) {
            current.awardedRewardKeys + perfectKey
        } else {
            current.awardedRewardKeys
        }

        val nextState = current.copy(
            balloonBestScore = if (gameId == GAME_BALLOON) newBest else current.balloonBestScore,
            trainBestScore = if (gameId == GAME_TRAIN) newBest else current.trainBestScore,
            treasureBestScore = if (gameId == GAME_TREASURE) newBest else current.treasureBestScore,
            gamesPoints = current.gamesPoints + (clampedScore * 10),
            gamesStars = current.gamesStars + totalStarsAwarded,
            completedGamesSessions = current.completedGamesSessions + 1,
            dailyGameBonusDate = todayKey,
            dailyGameBonusCount = nextTodayBonus,
            awardedRewardKeys = nextKeys,
            englishStars = current.englishStars + totalStarsAwarded,
            updatedAt = System.currentTimeMillis()
        )
        saveProgress(context, schoolCode, studentId, nextState)

        if (isStudentParticipant && totalStarsAwarded > 0) {
            val appCtx = context.applicationContext
            syncScope.launch {
                pushEnglishProgressToCloudBlocking(
                    context = appCtx,
                    state = nextState,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade
                )
            }
        }

        return GameSessionAwardResult(
            starsAwarded = totalStarsAwarded,
            isNewBest = isNewBest,
            bestScore = newBest,
            totalGameStars = nextState.gamesStars,
            reachedDailyPracticeCap = reachedDailyCap
        )
    }

    private fun currentDayKey(): String {
        val cal = java.util.Calendar.getInstance()
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(Locale.US, year, month, day)
    }

    suspend fun refreshFromCloudIfAvailable(
        context: Context,
        schoolCode: String,
        studentId: String
    ): EnglishOasisProgressState = withContext(Dispatchers.IO) {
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

    private fun parseProgressJson(raw: String): EnglishOasisProgressState {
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
        val stars = maxOf(obj.optInt("englishStars", 0), obj.optInt("totalStars", 0)).coerceAtLeast(0)
        return EnglishOasisProgressState(
            masteredLetters = readSet("masteredLetters"),
            masteredWords = readSet("masteredWords"),
            completedPhrases = readSet("completedPhrases"),
            gamesPoints = obj.optInt("gamesPoints", 0).coerceAtLeast(0),
            gamesStars = obj.optInt("gamesStars", 0).coerceAtLeast(0),
            balloonBestScore = obj.optInt("balloonBestScore", 0).coerceIn(0, 5),
            trainBestScore = obj.optInt("trainBestScore", 0).coerceIn(0, 5),
            treasureBestScore = obj.optInt("treasureBestScore", 0).coerceIn(0, 5),
            completedGamesSessions = obj.optInt("completedGamesSessions", 0).coerceAtLeast(0),
            dailyGameBonusDate = obj.optString("dailyGameBonusDate", ""),
            dailyGameBonusCount = obj.optInt("dailyGameBonusCount", 0).coerceAtLeast(0),
            englishStars = stars,
            awardedRewardKeys = readSet("awardedRewardKeys"),
            updatedAt = maxOf(obj.optLong("updatedAt", 0L), obj.optLong("lastUpdated", 0L))
        )
    }

    private fun serializeProgressJson(
        state: EnglishOasisProgressState,
        schoolCode: String,
        studentId: String,
        studentName: String = "",
        studentGrade: String = ""
    ): String {
        return JSONObject().apply {
            put("schoolCode", schoolCode)
            put("studentId", studentId)
            put("isStudent", true)
            put("accountRole", "STUDENT")
            if (studentName.isNotBlank()) put("studentName", studentName)
            if (studentGrade.isNotBlank()) {
                put("grade", ReadingAudioAndProgressEngine.normalizePrimaryGrade(studentGrade))
            }
            put("englishStars", state.totalStars)
            put("totalStars", state.totalStars)
            put("gamesPoints", state.gamesPoints)
            put("gamesStars", state.gamesStars)
            put("balloonBestScore", state.balloonBestScore)
            put("trainBestScore", state.trainBestScore)
            put("treasureBestScore", state.treasureBestScore)
            put("completedGamesSessions", state.completedGamesSessions)
            put("dailyGameBonusDate", state.dailyGameBonusDate)
            put("dailyGameBonusCount", state.dailyGameBonusCount)
            put("masteredLettersCount", state.masteredLettersCount)
            put("masteredWordsCount", state.masteredWordsCount)
            put("completedPhrasesCount", state.completedPhrasesCount)
            put("masteredLetters", JSONArray().apply { state.masteredLetters.sorted().forEach { put(it) } })
            put("masteredWords", JSONArray().apply { state.masteredWords.sorted().forEach { put(it) } })
            put("completedPhrases", JSONArray().apply { state.completedPhrases.sorted().forEach { put(it) } })
            put("awardedRewardKeys", JSONArray().apply { state.awardedRewardKeys.sorted().forEach { put(it) } })
            put("updatedAt", state.updatedAt)
            put("lastUpdated", state.updatedAt)
        }.toString()
    }

    private fun mergeProgress(
        local: EnglishOasisProgressState,
        remote: EnglishOasisProgressState
    ): EnglishOasisProgressState {
        val newestBonusDate = if (local.dailyGameBonusDate >= remote.dailyGameBonusDate) {
            local.dailyGameBonusDate
        } else {
            remote.dailyGameBonusDate
        }
        val mergedBonusCount = when {
            local.dailyGameBonusDate == remote.dailyGameBonusDate ->
                maxOf(local.dailyGameBonusCount, remote.dailyGameBonusCount)
            local.dailyGameBonusDate > remote.dailyGameBonusDate -> local.dailyGameBonusCount
            else -> remote.dailyGameBonusCount
        }
        return EnglishOasisProgressState(
            masteredLetters = local.masteredLetters + remote.masteredLetters,
            masteredWords = local.masteredWords + remote.masteredWords,
            completedPhrases = local.completedPhrases + remote.completedPhrases,
            gamesPoints = maxOf(local.gamesPoints, remote.gamesPoints),
            gamesStars = maxOf(local.gamesStars, remote.gamesStars),
            balloonBestScore = maxOf(local.balloonBestScore, remote.balloonBestScore),
            trainBestScore = maxOf(local.trainBestScore, remote.trainBestScore),
            treasureBestScore = maxOf(local.treasureBestScore, remote.treasureBestScore),
            completedGamesSessions = maxOf(local.completedGamesSessions, remote.completedGamesSessions),
            dailyGameBonusDate = newestBonusDate,
            dailyGameBonusCount = mergedBonusCount,
            englishStars = maxOf(local.englishStars, remote.englishStars),
            awardedRewardKeys = local.awardedRewardKeys + remote.awardedRewardKeys,
            updatedAt = maxOf(local.updatedAt, remote.updatedAt)
        )
    }

    private fun fetchProgressFromCloudBlocking(
        schoolCode: String,
        studentId: String
    ): EnglishOasisProgressState? {
        val endpoint = buildEnglishSyncUrl(schoolCode, studentId) ?: return null
        return runCatching {
            val conn = (URL(endpoint).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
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

    private fun pushEnglishProgressToCloudBlocking(
        context: Context,
        state: EnglishOasisProgressState,
        schoolCode: String,
        studentId: String,
        studentName: String,
        studentGrade: String
    ) {
        buildEnglishSyncUrl(schoolCode, studentId)?.let { endpoint ->
            runCatching {
                val payload = serializeProgressJson(
                    state = state,
                    schoolCode = schoolCode,
                    studentId = studentId,
                    studentName = studentName,
                    studentGrade = studentGrade
                )
                val conn = (URL(endpoint).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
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

        // مزامنة حقل englishStars داخل السجل العام للطالب ليظهر فوراً في «ساحة أبطال الصف»
        val readingStudentUrl = buildReadingStudentUrl(schoolCode, studentId) ?: return
        runCatching {
            var existingObj: JSONObject? = null
            val checkConn = (URL(readingStudentUrl).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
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
                put("quranStars", QuranOasisProgressStore.loadCachedTotalStars(context, schoolCode, studentId))
            }

            if (studentName.isNotBlank() && targetObj.optString("studentName", "").isBlank()) {
                targetObj.put("studentName", studentName)
            }
            if (studentGrade.isNotBlank() && targetObj.optString("grade", "").isBlank()) {
                targetObj.put("grade", ReadingAudioAndProgressEngine.normalizePrimaryGrade(studentGrade))
            }
            val existingEnglish = targetObj.optInt("englishStars", 0).coerceAtLeast(0)
            targetObj.put("englishStars", maxOf(existingEnglish, state.totalStars))
            targetObj.put("updatedAt", state.updatedAt)
            targetObj.put("lastUpdated", state.updatedAt)

            val putConn = (URL(readingStudentUrl).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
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

    fun isSoundEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean("english_sound_enabled", true)
    }

    fun saveSoundEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("english_sound_enabled", enabled).apply()
    }
    fun isArabicExplainEnabled(context: Context) = context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE).getBoolean("english_ar_explain", true)
    fun saveArabicExplainEnabled(context: Context, enabled: Boolean) { context.applicationContext.getSharedPreferences(AUDIO_SETTINGS_PREFS, Context.MODE_PRIVATE).edit().putBoolean("english_ar_explain", enabled).apply() }

    fun toArabicIndicDigits(value: Int): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return value.coerceAtLeast(0).toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }
}
