package com.example.model

import org.json.JSONArray
import org.json.JSONObject

object LocalCurriculumCodec {
    fun statsToJson(st: CurriculumProcessingStats): JSONObject = JSONObject().apply {
        put("totalPages", st.totalPages); put("processedPages", st.processedPages)
        put("textPages", st.textPages); put("ocrPages", st.ocrPages)
        put("failedPages", st.failedPages); put("unconfirmedItemsCount", st.unconfirmedItemsCount)
        put("lightMemoryMode", st.lightMemoryMode); put("sourceFingerprint", st.sourceFingerprint)
        put("processingDurationSec", st.processingDurationSec)
        put("processedLocallyOffline", st.processedLocallyOffline)
        put("exceptionApprovedBy", st.exceptionApprovedBy); put("exceptionReason", st.exceptionReason)
        put("failedPageNumbers", JSONArray().apply { st.failedPageNumbers.forEach { put(it) } })
        put("tocComparison", JSONArray().apply {
            st.tocComparison.take(150).forEach { tc ->
                put(JSONObject().apply {
                    put("tocTitle", tc.tocTitle); put("matchedTitle", tc.matchedTitle)
                    put("foundInBody", tc.foundInBody); put("tocPage", tc.tocPage)
                    put("bodyStartPage", tc.bodyStartPage); put("itemType", tc.itemType)
                })
            }
        })
    }

    fun statsFromJson(so: JSONObject?): CurriculumProcessingStats? {
        if (so == null) return null
        val fp = so.optJSONArray("failedPageNumbers") ?: JSONArray()
        val tc = so.optJSONArray("tocComparison") ?: JSONArray()
        return CurriculumProcessingStats(
            totalPages = so.optInt("totalPages", 0), processedPages = so.optInt("processedPages", 0),
            textPages = so.optInt("textPages", 0), ocrPages = so.optInt("ocrPages", 0),
            failedPages = so.optInt("failedPages", 0), unconfirmedItemsCount = so.optInt("unconfirmedItemsCount", 0),
            lightMemoryMode = so.optBoolean("lightMemoryMode", false),
            sourceFingerprint = so.optString("sourceFingerprint", ""),
            processingDurationSec = so.optInt("processingDurationSec", 0),
            processedLocallyOffline = so.optBoolean("processedLocallyOffline", true),
            exceptionApprovedBy = so.optString("exceptionApprovedBy", ""),
            exceptionReason = so.optString("exceptionReason", ""),
            failedPageNumbers = (0 until fp.length()).map { fp.optInt(it) }.filter { it > 0 },
            tocComparison = (0 until tc.length()).mapNotNull { i ->
                tc.optJSONObject(i)?.let { o ->
                    TocComparisonItem(o.optString("tocTitle"), o.optString("matchedTitle"), o.optBoolean("foundInBody"), o.optInt("tocPage"), o.optInt("bodyStartPage"), o.optString("itemType", "LESSON"))
                }
            }
        )
    }
}
