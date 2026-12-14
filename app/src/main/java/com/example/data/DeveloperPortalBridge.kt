package com.example.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

data class PortalBroadcastItem(
    val id: String,
    val title: String,
    val message: String,
    val audience: String,
    val targetSchoolId: String,
    val createdAt: String = "",
    val iconKey: String = "BELL",
    val senderName: String = "إدارة المنصة التقنية"
)

data class ServiceGateStatus(
    val status: String = "ENABLED_FREE",
    val trialExpiryDate: String = ""
)

data class DeveloperGovernanceState(
    val schoolId: String = "",
    val schoolName: String = "",
    val accountTier: String = "TRIAL",
    val isOfficiallyActivated: Boolean = false,
    val isRegistrySynced: Boolean = false,
    val appliedPlanId: String = "",
    val appliedPlanName: String = "",
    val subscriptionExpiryDate: String = "",
    val daysRemaining: Int? = null,
    val graceDays: Int = 0,
    val isActive: Boolean = true,
    val isSuspended: Boolean = false,
    val suspendReason: String = "",
    val maxStudentsLimit: Int = 500,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "",
    val forceUpdate: Boolean = false,
    val updateNotes: String = "",
    val updateDownloadUrl: String = "",
    val serviceStatuses: Map<String, ServiceGateStatus> = emptyMap(),
    val broadcasts: List<PortalBroadcastItem> = emptyList(),
    val broadcastsSynced: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val forceShowUpdateNonce: Long = 0L
) {
    fun isServiceLocked(serviceKey: String): Boolean {
        val info = serviceStatuses[serviceKey] ?: return false
        val st = info.status.uppercase()
        if (st == "LOCKED" || st == "DISABLED" || st == "OFF" || st == "SUSPENDED") return true
        if (st == "TRIAL" && info.trialExpiryDate.isNotBlank()) {
            val left = DeveloperPortalBridge.daysUntilIso(info.trialExpiryDate)
            if (left != null && left < 0) return true
        }
        return false
    }

    fun isSchoolBlocked(): Boolean {
        if (isSuspended || !isActive) return true
        val tier = accountTier.uppercase()
        return tier == "SUSPENDED" || tier == "EXPIRED"
    }
}

object DeveloperPortalBridge {
    private const val DATABASE_URL = "https://madrasati-app-d51dd-default-rtdb.firebaseio.com"
    private const val TIMEOUT_MS = 8000
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(DeveloperGovernanceState())
    val state: StateFlow<DeveloperGovernanceState> = _state.asStateFlow()

    fun serviceKeyForSection(sectionName: String): String? = when (sectionName) {
        "LIVE_OPERATIONS_RADAR" -> "live_operations_radar"
        "GATE_LIVE_MONITOR" -> "gate_live_monitor"
        "CLASSROOM_LIVE_VIDEO" -> "classroom_live_video"
        "ATTENDANCE" -> "attendance_core"
        "STAFF_SELF_ATTENDANCE", "STAFF_ATTENDANCE_ADMIN" -> "staff_attendance"
        "SCHEDULE_HOMEWORK" -> "schedules_homework"
        "EXAMS_GRADES" -> "exams_grades_cards"
        "RESULTS_ISSUANCE" -> "results_issuance"
        "STUDENT_COMPREHENSIVE_ARCHIVE" -> "student_comprehensive_archive"
        "HONOR_ROLL" -> "honor_roll"
        "TEACHER_EVALUATION" -> "teacher_evaluation"
        "REPORTS_CHAT" -> "daily_behavior_reports"
        "STUDENT_ACTIVITIES" -> "activities_events_gallery"
        "EVENTS_NEWS" -> "events_news"
        "CURRICULUM_BOOKS" -> "study_materials_quizzes"
        "TUITION_FEES" -> "tuition_fees"
        "SCHOOL_TRANSPORT" -> "bus_tracking"
        "LIVE_AUDIO_BROADCAST" -> "live_audio_broadcast"
        else -> null
    }

    fun isNewerVersionName(remote: String, local: String): Boolean {
        val r = remote.trim().split(".").mapNotNull { it.toIntOrNull() }
        val l = local.trim().split(".").mapNotNull { it.toIntOrNull() }
        if (r.isEmpty() || l.isEmpty()) return false
        for (i in 0 until maxOf(r.size, l.size)) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    fun normalizeUrl(raw: String): String {
        val u = raw.trim()
        if (u.isBlank()) return ""
        return if (u.startsWith("http://", true) || u.startsWith("https://", true)) u else "https://$u"
    }

    fun requestShowUpdateScreen() { _state.value = _state.value.copy(forceShowUpdateNonce = System.currentTimeMillis()) }

    fun syncInBackground(schoolId: String) {
        scope.launch { syncNow(schoolId.trim()) }
    }

    fun syncNow(schoolId: String) {
        val cleanSid = schoolId.trim()
        var current = _state.value.copy(schoolId = cleanSid.ifBlank { _state.value.schoolId })

        httpGet("$DATABASE_URL/global_app_update_config.json")?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()?.let { obj ->
                current = current.copy(
                    maintenanceMode = obj.optBoolean("maintenanceMode", false),
                    maintenanceMessage = obj.optString("maintenanceMessage", ""),
                    latestVersionCode = obj.optInt("latestVersionCode", 1),
                    latestVersionName = obj.optString("latestVersionName", ""),
                    forceUpdate = obj.optBoolean("isForceUpdate", obj.optBoolean("forceUpdate", false)),
                    updateNotes = obj.optString("releaseNotes", obj.optString("updateNotes", "")),
                    updateDownloadUrl = normalizeUrl(obj.optString("downloadUrl", ""))
                )
            }
        }

        if (cleanSid.isNotBlank()) {
            val schoolObj = httpGet("$DATABASE_URL/schools_registry/$cleanSid.json")
                ?.let { runCatching { JSONObject(it) }.getOrNull() }
                ?: findSchoolInRegistryPayload(cleanSid)

            var entPlanId = ""
            var entPlanName = ""
            var entServicesMap = current.serviceStatuses
            httpGet("$DATABASE_URL/schools/$cleanSid/developer_entitlements.json")?.let { raw ->
                runCatching { JSONObject(raw) }.getOrNull()?.let { entObj ->
                    entPlanId = entObj.optString("appliedPlanId", "").trim()
                    entPlanName = entObj.optString("appliedPlanName", "").trim()
                    entObj.optJSONObject("services")?.let { servicesObj ->
                        val map = mutableMapOf<String, ServiceGateStatus>()
                        val keys = servicesObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            servicesObj.optJSONObject(k)?.let {
                                map[k] = ServiceGateStatus(
                                    status = it.optString("status", "ENABLED_FREE"),
                                    trialExpiryDate = it.optString("trialExpiryDate", "")
                                )
                            }
                        }
                        entServicesMap = map
                    }
                }
            }

            val officialTiers = setOf("OFFICIAL", "PRO", "LIFETIME", "PERMANENT", "UNLIMITED", "ENTERPRISE", "GOLD", "PREMIUM")
            val trialTiers = setOf("TRIAL", "GRACE", "GRACE_PERIOD", "TEMP", "TEMPORARY", "DEMO")
            val planTextLower = (entPlanId + " " + entPlanName).lowercase()
            val isEntitlementTrial = planTextLower.contains("trial") || planTextLower.contains("تجريب") ||
                planTextLower.contains("demo") || planTextLower.contains("temp") ||
                (entServicesMap.isNotEmpty() && entServicesMap.values.count { it.status.equals("TRIAL", ignoreCase = true) } >= (entServicesMap.size / 2).coerceAtLeast(1))
            val isEntitlementOfficial = entPlanId.isNotBlank() && !isEntitlementTrial &&
                (planTextLower.contains("official") || planTextLower.contains("pro") || planTextLower.contains("gold") ||
                    planTextLower.contains("lifetime") || planTextLower.contains("annual") || planTextLower.contains("رسمي") ||
                    planTextLower.contains("برو") || planTextLower.contains("ذهبي") || planTextLower.contains("دائم"))

            if (schoolObj != null) {
                val expiry = schoolObj.optString("subscriptionExpiryDate", "").ifBlank {
                    entServicesMap.values.firstOrNull { it.trialExpiryDate.isNotBlank() }?.trialExpiryDate.orEmpty()
                }
                val daysLeft = daysUntilIso(expiry)
                val explicitTier = schoolObj.optString("accountTier", "").trim().uppercase()
                val grace = schoolObj.optInt("graceDays", 0)
                val effectiveTier = when {
                    schoolObj.optBoolean("isSuspended", false) || !schoolObj.optBoolean("isActive", true) -> "SUSPENDED"
                    explicitTier == "FREE" -> "FREE"
                    daysLeft != null && daysLeft < 0 -> if (grace > 0 && (-daysLeft) <= grace) "GRACE" else "EXPIRED"
                    explicitTier in trialTiers || isEntitlementTrial -> "TRIAL"
                    explicitTier in officialTiers -> explicitTier
                    isEntitlementOfficial -> "OFFICIAL"
                    else -> "TRIAL"
                }
                val isOfficialPro = effectiveTier in officialTiers
                current = current.copy(
                    schoolId = cleanSid,
                    schoolName = schoolObj.optString("schoolName", current.schoolName).ifBlank { current.schoolName },
                    accountTier = effectiveTier,
                    isOfficiallyActivated = isOfficialPro,
                    isRegistrySynced = true,
                    appliedPlanId = entPlanId,
                    appliedPlanName = entPlanName,
                    subscriptionExpiryDate = expiry,
                    daysRemaining = daysLeft,
                    graceDays = grace,
                    isActive = schoolObj.optBoolean("isActive", true),
                    isSuspended = schoolObj.optBoolean("isSuspended", false),
                    suspendReason = schoolObj.optString("suspendReason", ""),
                    maxStudentsLimit = schoolObj.optInt("maxStudentsLimit", 500),
                    serviceStatuses = entServicesMap
                )
            } else if (entPlanId.isNotBlank() || entServicesMap.isNotEmpty()) {
                val fallbackTier = if (isEntitlementOfficial) "OFFICIAL" else "TRIAL"
                current = current.copy(
                    appliedPlanId = entPlanId,
                    appliedPlanName = entPlanName,
                    accountTier = fallbackTier,
                    isOfficiallyActivated = fallbackTier in officialTiers,
                    isRegistrySynced = true,
                    serviceStatuses = entServicesMap
                )
            }
        }

        httpGetRaw("$DATABASE_URL/developer_broadcasts_registry.json")?.let { raw ->
            val list = mutableListOf<PortalBroadcastItem>()
            if (raw.isNotEmpty() && raw != "null") {
                runCatching { JSONObject(raw) }.getOrNull()?.let { obj ->
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val item = obj.optJSONObject(k) ?: continue
                        if (!item.optBoolean("isActive", true)) continue
                        val expDate = item.optString("expiresAt", item.optString("expiryDate", "")).trim()
                        val expDays = if (expDate.isNotBlank()) daysUntilIso(expDate) else null
                        if (expDays != null && expDays < 0) continue
                        val aud = item.optString("audience", "ALL").uppercase()
                        val targetSid = item.optString("targetSchoolId", "")
                        val matches = aud.startsWith("ALL") ||
                            ((aud.contains("SPECIFIC") || aud.contains("SINGLE")) && targetSid.equals(cleanSid, ignoreCase = true)) ||
                            (aud.contains("TRIAL") && current.accountTier == "TRIAL") ||
                            (aud.contains("OFFICIAL") && current.accountTier == "OFFICIAL")
                        if (matches) {
                            val millis = item.optLong("createdAt", 0L)
                            val dateStr = if (millis > 1_000_000_000L) {
                                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                            } else {
                                item.optString("createdAt", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
                            }
                            list.add(
                                PortalBroadcastItem(
                                    id = item.optString("id", k),
                                    title = item.optString("title", "تعميم المنصة"),
                                    message = item.optString("message", "").ifBlank { item.optString("body", "") }.ifBlank { item.optString("content", "") }.ifBlank { item.optString("text", "") },
                                    audience = aud,
                                    targetSchoolId = targetSid,
                                    createdAt = dateStr,
                                    iconKey = item.optString("iconKey", "BELL"),
                                    senderName = item.optString("senderName", "إدارة المنصة التقنية")
                                )
                            )
                        }
                    }
                }
            }
            current = current.copy(broadcasts = list, broadcastsSynced = true)
        }

        _state.value = current.copy(lastSyncedAt = System.currentTimeMillis())
    }

    private fun findSchoolInRegistryPayload(schoolId: String): JSONObject? {
        val raw = httpGet("$DATABASE_URL/schools_registry.json") ?: return null
        val payload = runCatching { JSONObject(raw) }.getOrNull()?.optString("payloadJson", "")?.trim() ?: return null
        if (!payload.startsWith("[")) return null
        val arr = runCatching { JSONArray(payload) }.getOrNull() ?: return null
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (item.optString("schoolId").equals(schoolId, ignoreCase = true)) return item
        }
        return null
    }

    internal fun daysUntilIso(iso: String): Int? {
        if (iso.isBlank()) return null
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val target = sdf.parse(iso.take(10))?.time ?: return null
            val today = sdf.parse(sdf.format(Date()))?.time ?: return null
            round((target - today).toDouble() / 86_400_000.0).toInt()
        }.getOrNull()
    }

    private fun httpGet(urlStr: String): String? =
        httpGetRaw(urlStr)?.takeIf { it.isNotEmpty() && it != "null" }

    private fun httpGetRaw(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).let { com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(it) }).apply {
            requestMethod = "GET"
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        if (conn.responseCode in 200..299) {
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }.trim()
        } else null
    }.getOrNull()
}
