package com.example.livebroadcast

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class YouTubeOAuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val channelId: String,
    val channelTitle: String
)

data class YouTubeBroadcastBundle(
    val broadcastId: String,
    val streamId: String,
    val rtmpUrl: String
)

data class YouTubeOAuthSession(
    val authUrl: String,
    val redirectUri: String,
    val codeVerifier: String,
    val serverSocket: ServerSocket
)

object ClassroomYouTubeApi {
    private const val OAUTH_AUTH = "https://accounts.google.com/o/oauth2/v2/auth"
    private const val OAUTH_TOKEN = "https://oauth2.googleapis.com/token"
    private const val YT_API = "https://www.googleapis.com/youtube/v3"
    private const val YT_SCOPE = "https://www.googleapis.com/auth/youtube"

    fun prepareLoopbackOAuth(clientId: String): YouTubeOAuthSession {
        val cid = clientId.trim()
        require(cid.isNotEmpty()) { "يرجى إدخال Client ID أولاً" }
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        server.soTimeout = 180_000
        val redirectUri = "http://127.0.0.1:${server.localPort}"
        val rnd = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(rnd, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val sha = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(sha, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        val authUrl = "$OAUTH_AUTH?client_id=${urlEnc(cid)}&redirect_uri=${urlEnc(redirectUri)}" +
            "&response_type=code&scope=${urlEnc(YT_SCOPE)}&access_type=offline&prompt=consent" +
            "&code_challenge=${urlEnc(challenge)}&code_challenge_method=S256"
        return YouTubeOAuthSession(authUrl, redirectUri, verifier, server)
    }

    suspend fun awaitOAuthAndExchange(
        session: YouTubeOAuthSession,
        clientId: String,
        clientSecret: String
    ): Result<YouTubeOAuthTokens> = withContext(Dispatchers.IO) {
        try {
            val authCode = session.serverSocket.use { server ->
                server.accept().use { sock ->
                    sock.soTimeout = 15_000
                    val line = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8)).readLine().orEmpty()
                    val params = parseQueryParams(line.substringAfter(" ", "").substringBefore(" ", "").substringAfter("?", ""))
                    val code = params["code"].orEmpty()
                    val err = params["error"].orEmpty()
                    val msg = if (code.isNotEmpty()) "تمت الموافقة بنجاح، ارجع الآن لتطبيق مدرستي الذكية."
                    else "لم يكتمل الربط (${err.ifEmpty { "ملغى" }})، ارجع للتطبيق وحاول مجدداً."
                    val html = "<!DOCTYPE html><html lang='ar' dir='rtl'><meta charset='utf-8'><body style='font-family:sans-serif;background:#0f172a;color:#f8fafc;text-align:center;padding:40px;'><h2>$msg</h2></body></html>".toByteArray(Charsets.UTF_8)
                    val hdr = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=UTF-8\r\nContent-Length: ${html.size}\r\nConnection: close\r\n\r\n"
                    sock.getOutputStream().write(hdr.toByteArray(Charsets.US_ASCII))
                    sock.getOutputStream().write(html)
                    sock.getOutputStream().flush()
                    if (err.isNotEmpty()) return@withContext Result.failure(IllegalStateException("تم رفض الصلاحية من Google ($err)"))
                    code
                }
            }
            if (authCode.isBlank()) return@withContext Result.failure(IllegalStateException("لم يُستلم رمز التفويض من Google"))

            val form = buildFormBody(mapOf(
                "code" to authCode, "client_id" to clientId.trim(), "client_secret" to clientSecret.trim(),
                "redirect_uri" to session.redirectUri, "code_verifier" to session.codeVerifier, "grant_type" to "authorization_code"
            ))
            val (st, raw) = httpRequest(OAUTH_TOKEN, "POST", form, "application/x-www-form-urlencoded")
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (st !in 200..299 || json == null) return@withContext Result.failure(IllegalStateException(translateApiError(st, raw)))
            val access = json.optString("access_token").trim()
            val refresh = json.optString("refresh_token").trim()
            if (access.isEmpty() || refresh.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("لم يُرجِع Google رمز التجديد الدائم (refresh_token). أعد المحاولة."))
            }
            val (chId, chTitle) = fetchMyChannelInfo(access)
            Result.success(YouTubeOAuthTokens(access, refresh, chId, chTitle))
        } catch (_: SocketTimeoutException) {
            Result.failure(IllegalStateException("انتهت مهلة انتظار المتصفح. حاول مجدداً."))
        } catch (t: Throwable) {
            Result.failure(IllegalStateException(t.message ?: "تعذر إكمال ربط قناة يوتيوب"))
        }
    }

    suspend fun refreshAccessToken(clientId: String, clientSecret: String, refreshToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val form = buildFormBody(mapOf(
                    "client_id" to clientId.trim(), "client_secret" to clientSecret.trim(),
                    "refresh_token" to refreshToken.trim(), "grant_type" to "refresh_token"
                ))
                val (st, raw) = httpRequest(OAUTH_TOKEN, "POST", form, "application/x-www-form-urlencoded")
                val token = runCatching { JSONObject(raw).optString("access_token").trim() }.getOrDefault("")
                if (st in 200..299 && token.isNotEmpty()) Result.success(token)
                else Result.failure(IllegalStateException(translateApiError(st, raw)))
            } catch (t: Throwable) {
                Result.failure(IllegalStateException(t.message ?: "تعذر الاتصال بخوادم Google"))
            }
        }

    suspend fun createUnlistedLiveBroadcast(
        clientId: String,
        clientSecret: String,
        refreshToken: String,
        title: String,
        description: String
    ): Result<YouTubeBroadcastBundle> = withContext(Dispatchers.IO) {
        val token = refreshAccessToken(clientId, clientSecret, refreshToken)
            .getOrElse { return@withContext Result.failure(it) }
        try {
            val bBody = JSONObject().apply {
                put("snippet", JSONObject().apply {
                    put("title", title.take(95))
                    put("description", description.take(400))
                    put("scheduledStartTime", utcIsoNow(5))
                })
                put("status", JSONObject().apply {
                    put("privacyStatus", "unlisted")
                    put("selfDeclaredMadeForKids", false)
                })
                put("contentDetails", JSONObject().apply {
                    put("enableAutoStart", true)
                    put("enableAutoStop", true)
                    put("enableEmbed", true)
                    put("enableDvr", false)
                    put("latencyPreference", "low")
                })
            }
            val (bSt, bRaw) = httpRequest("$YT_API/liveBroadcasts?part=snippet,status,contentDetails", "POST", bBody.toString(), bearerToken = token)
            val bId = runCatching { JSONObject(bRaw).optString("id").trim() }.getOrDefault("")
            if (bSt !in 200..299 || bId.isEmpty()) return@withContext Result.failure(IllegalStateException(translateApiError(bSt, bRaw)))

            val sBody = JSONObject().apply {
                put("snippet", JSONObject().put("title", "Madrastuna - ${title.take(60)}"))
                put("cdn", JSONObject().apply {
                    put("frameRate", "variable")
                    put("ingestionType", "rtmp")
                    put("resolution", "variable")
                })
                put("contentDetails", JSONObject().put("isReusable", false))
            }
            val (sSt, sRaw) = httpRequest("$YT_API/liveStreams?part=snippet,cdn,contentDetails,status", "POST", sBody.toString(), bearerToken = token)
            val sJson = runCatching { JSONObject(sRaw) }.getOrNull()
            val sId = sJson?.optString("id").orEmpty().trim()
            val info = sJson?.optJSONObject("cdn")?.optJSONObject("ingestionInfo")
            val addr = info?.optString("ingestionAddress").orEmpty().trim()
            val key = info?.optString("streamName").orEmpty().trim()
            if (sSt !in 200..299 || sId.isEmpty() || addr.isEmpty() || key.isEmpty()) {
                return@withContext Result.failure(IllegalStateException(translateApiError(sSt, sRaw)))
            }

            val (bindSt, bindRaw) = httpRequest("$YT_API/liveBroadcasts/bind?id=${urlEnc(bId)}&part=id,contentDetails&streamId=${urlEnc(sId)}", "POST", "", bearerToken = token)
            if (bindSt !in 200..299) return@withContext Result.failure(IllegalStateException(translateApiError(bindSt, bindRaw)))

            Result.success(YouTubeBroadcastBundle(bId, sId, "${addr.trimEnd('/')}/$key"))
        } catch (t: Throwable) {
            Result.failure(IllegalStateException(t.message ?: "تعذر تجهيز البث المباشر على يوتيوب"))
        }
    }

    suspend fun completeLiveBroadcast(clientId: String, clientSecret: String, refreshToken: String, broadcastId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (broadcastId.isBlank() || refreshToken.isBlank()) return@withContext Result.success(Unit)
            val token = refreshAccessToken(clientId, clientSecret, refreshToken).getOrElse { return@withContext Result.failure(it) }
            runCatching {
                httpRequest("$YT_API/liveBroadcasts/transition?broadcastStatus=complete&id=${urlEnc(broadcastId)}&part=status", "POST", "", bearerToken = token)
                Unit
            }
        }

    private fun fetchMyChannelInfo(accessToken: String): Pair<String, String> {
        val (st, raw) = httpRequest("$YT_API/channels?part=snippet&mine=true", "GET", bearerToken = accessToken)
        if (st !in 200..299) return "" to "قناة المدرسة على يوتيوب"
        val first = runCatching { JSONObject(raw).optJSONArray("items")?.optJSONObject(0) }.getOrNull()
        val id = first?.optString("id").orEmpty()
        val title = first?.optJSONObject("snippet")?.optString("title").orEmpty().ifBlank { "قناة المدرسة على يوتيوب" }
        return id to title
    }

    private fun translateApiError(status: Int, raw: String): String {
        val low = raw.lowercase(Locale.ROOT)
        return when {
            low.contains("livestreamingnotenabled") -> "ميزة البث المباشر لم تتفعّل بعد في القناة (تأكد من انتهاء مدة الـ 24 ساعة)."
            low.contains("invalid_grant") -> "انتهت صلاحية ربط القناة، يرجى إعادة الربط من لوحة المدير."
            low.contains("quotaexceeded") -> "تم استهلاك الحد اليومي المجاني لطلبات YouTube API."
            low.contains("access_denied") || low.contains("insufficientpermissions") -> "الصلاحيات غير مكتملة، تأكد من إضافة بريد القناة في Test users."
            low.contains("invalid_client") -> "بيانات Client ID أو Client Secret غير صحيحة."
            else -> {
                val msg = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty() }.getOrDefault("")
                if (msg.isNotBlank()) "خطأ من يوتيوب ($status): $msg" else "تعذر إتمام الطلب مع يوتيوب (رمز $status)"
            }
        }
    }

    private fun httpRequest(
        url: String,
        method: String,
        body: String? = null,
        contentType: String = "application/json; charset=UTF-8",
        bearerToken: String? = null
    ): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 15_000; readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (!bearerToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $bearerToken")
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", contentType) }
        }
        return try {
            if (body != null) OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val s = if (code in 200..299) conn.inputStream else conn.errorStream
            code to (s?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty())
        } finally { conn.disconnect() }
    }

    private fun buildFormBody(params: Map<String, String>): String =
        params.entries.joinToString("&") { (k, v) -> "${urlEnc(k)}=${urlEnc(v)}" }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&").mapNotNull { p ->
            val i = p.indexOf('=')
            if (i > 0) URLDecoder.decode(p.substring(0, i), "UTF-8") to URLDecoder.decode(p.substring(i + 1), "UTF-8") else null
        }.toMap()
    }

    private fun urlEnc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun utcIsoNow(offsetSeconds: Long = 0L): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(System.currentTimeMillis() + offsetSeconds * 1000L))
    }
}
