package com.example.data
import org.json.*
object CloudUsersPayloadMerger {
    fun extract(subCol: String, root: JSONObject): String {
        val raw = root.optString("payloadJson", "").trim()
        if (subCol != "users") return raw
        val arr = if (raw.startsWith("[")) runCatching { JSONArray(raw) }.getOrElse { JSONArray() } else JSONArray()
        val dirs = mutableListOf<JSONObject>(); val ks = root.keys()
        while (ks.hasNext()) { val k = ks.next(); if (k !in setOf("payloadJson","updatedAt","collection","schoolId")) root.optJSONObject(k)?.takeIf { it.has("username") || it.has("passwordHash") || it.has("password") }?.let(dirs::add) }
        if (dirs.isEmpty()) return raw
        val out = JSONArray(); val seen = mutableSetOf<String>(); val byU = dirs.associateBy { it.optString("username").trim().lowercase() }
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue; val u = o.optString("username").trim().lowercase(); val ov = byU[u]
            if (ov != null && ov.optBoolean("forcePrincipalPasswordSync", false)) {
                val m = JSONObject(o.toString()); val p = ov.optString("passwordHash").trim().ifBlank { ov.optString("password").trim() }
                if (p.isNotBlank()) m.put("passwordHash", p).put("password", p)
                out.put(m); seen.add(u)
            } else { out.put(o); if (u.isNotBlank()) seen.add(u) }
        }
        dirs.forEach { d -> val u = d.optString("username").trim().lowercase(); if (u.isNotBlank() && seen.add(u)) out.put(d) }
        return out.toString()
    }
}
