package com.example.ui.screens
import org.json.JSONArray
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import android.webkit.WebChromeClient
import android.webkit.ConsoleMessage
import android.view.ViewGroup
import android.view.View
import android.view.MotionEvent
import android.os.Handler
import android.graphics.Color as AndroidColor

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.FirebaseConfigConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.*

data class LiveBusLocation(
    val routeId: String = "default_route",
    val driverName: String = "",
    val routeName: String = "",
    val vehicleInfo: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val speedKmh: Float = 0f,
    val bearing: Float = 0f,
    val isTrackingActive: Boolean = false,
    val phaseLabel: String = "",
    val destLat: Double = 0.0,
    val destLng: Double = 0.0,
    val destLabel: String = "المدرسة",
    val updatedAtMillis: Long = 0L
) {
    val hasValidCoords: Boolean get() = latitude != 0.0 && longitude != 0.0
    val hasValidDest: Boolean get() = destLat != 0.0 && destLng != 0.0
}

object LiveBusGpsCloudStore {
    private const val PREFS_NAME = "madrasati_bus_gps_prefs"
    private const val KEY_MAP_STYLE = "preferred_map_style"
    private val cloudScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _localCache = MutableStateFlow<Map<String, LiveBusLocation>>(emptyMap())
    val localCache: StateFlow<Map<String, LiveBusLocation>> = _localCache.asStateFlow()
    private val _destCache = MutableStateFlow<Map<String, Pair<Double, Double>>>(emptyMap())
    val destCache: StateFlow<Map<String, Pair<Double, Double>>> = _destCache.asStateFlow()

    private fun safeKey(raw: String): String {
        val cleaned = raw.trim().ifBlank { "default" }
            .replace(Regex("[.#$\\[\\]/\\s]+"), "_")
        return URLEncoder.encode(cleaned, "UTF-8")
    }

    private fun baseUrl(schoolId: String): String =
        "${FirebaseConfigConstants.DATABASE_URL.trimEnd('/')}/schools/${safeKey(schoolId)}/live_bus_locations"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun savePreferredMapStyle(context: Context, style: String) {
        val v = if (style == "satellite") "satellite" else "street"
        prefs(context).edit().putString(KEY_MAP_STYLE, v).apply()
    }

    fun loadPreferredMapStyle(context: Context): String =
        prefs(context).getString(KEY_MAP_STYLE, "street") ?: "street"

    fun saveLocalSchoolDest(context: Context, schoolId: String, lat: Double, lng: Double, label: String = "المدرسة") {
        val sk = safeKey(schoolId)
        prefs(context).edit()
            .putString("dest_lat_$sk", lat.toString())
            .putString("dest_lng_$sk", lng.toString())
            .putString("dest_lbl_$sk", label)
            .apply()
        _destCache.value = _destCache.value + (sk to (lat to lng))
    }

    fun loadLocalSchoolDest(context: Context, schoolId: String): Pair<Double, Double>? {
        val sk = safeKey(schoolId)
        val sp = prefs(context)
        val lat = sp.getString("dest_lat_$sk", null)?.toDoubleOrNull()
        val lng = sp.getString("dest_lng_$sk", null)?.toDoubleOrNull()
        if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
            _destCache.value = _destCache.value + (sk to (lat to lng))
            return lat to lng
        }
        return _destCache.value[sk]
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    fun formatAgo(millis: Long): String {
        if (millis <= 0L) return "لا يوجد بث بعد"
        val diffSec = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 10 -> "الآن"
            diffSec < 60 -> "قبل $diffSec ثانية"
            diffSec < 3600 -> "قبل ${diffSec / 60} دقيقة"
            else -> SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(millis))
        }
    }

    suspend fun publishLocation(schoolId: String, loc: LiveBusLocation): Boolean = withContext(Dispatchers.IO) {
        val key = "${safeKey(schoolId)}_${safeKey(loc.routeId)}"
        _localCache.value = _localCache.value + (key to loc)
        runCatching {
            val url = URL("${baseUrl(schoolId)}/${safeKey(loc.routeId)}.json")
            val conn = (com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(url)).apply {
                requestMethod = "PUT"; connectTimeout = 6000; readTimeout = 6000; doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().apply {
                put("routeId", loc.routeId); put("driverName", loc.driverName)
                put("routeName", loc.routeName); put("vehicleInfo", loc.vehicleInfo)
                put("latitude", loc.latitude); put("longitude", loc.longitude)
                put("speedKmh", loc.speedKmh.toDouble()); put("bearing", loc.bearing.toDouble())
                put("isTrackingActive", loc.isTrackingActive); put("phaseLabel", loc.phaseLabel)
                put("destLat", loc.destLat); put("destLng", loc.destLng)
                put("destLabel", loc.destLabel); put("updatedAtMillis", loc.updatedAtMillis)
            }.toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        }.getOrDefault(false)
    }

    suspend fun saveSchoolDestinationWithStatus(
        schoolId: String, lat: Double, lng: Double, label: String = "المدرسة"
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        _destCache.value = _destCache.value + (safeKey(schoolId) to (lat to lng))
        runCatching {
            val url = URL("${baseUrl(schoolId)}/_school_dest.json")
            val conn = (com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(url)).apply {
                requestMethod = "PUT"; connectTimeout = 8000; readTimeout = 8000; doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().apply {
                put("lat", lat); put("lng", lng); put("label", label)
                put("updatedAtMillis", System.currentTimeMillis())
            }.toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) true to "ok" else false to "HTTP $code"
        }.getOrElse { false to "تعذّر الاتصال بالسحابة" }
    }

    suspend fun saveSchoolDestination(schoolId: String, lat: Double, lng: Double, label: String = "المدرسة"): Boolean =
        saveSchoolDestinationWithStatus(schoolId, lat, lng, label).first

    fun persistAndSyncSchoolDestination(
        context: Context, schoolId: String, lat: Double, lng: Double, label: String = "المدرسة",
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        saveLocalSchoolDest(appCtx, schoolId, lat, lng, label)
        val mainHandler = Handler(Looper.getMainLooper())
        cloudScope.launch {
            val (ok, msg) = saveSchoolDestinationWithStatus(schoolId, lat, lng, label)
            mainHandler.post { onResult?.invoke(ok, msg) }
        }
    }

    suspend fun fetchSchoolDestination(schoolId: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        val sk = safeKey(schoolId)
        val res = runCatching {
            val conn = (com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(URL("${baseUrl(schoolId)}/_school_dest.json"))).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            val code = conn.responseCode
            if (code !in 200..299) { conn.disconnect(); return@runCatching null }
            val txt = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (txt.isBlank() || txt == "null") return@runCatching null
            val o = JSONObject(txt)
            val lat = o.optDouble("lat", 0.0); val lng = o.optDouble("lng", 0.0)
            if (lat == 0.0 && lng == 0.0) null else (lat to lng)
        }.getOrNull()
        if (res != null) _destCache.value = _destCache.value + (sk to res)
        res ?: _destCache.value[sk]
    }

    suspend fun fetchSchoolDestinationOrLocal(context: Context, schoolId: String): Pair<Double, Double>? =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val local = loadLocalSchoolDest(appCtx, schoolId)
            val (httpOk, remote) = runCatching {
                val conn = (com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(URL("${baseUrl(schoolId)}/_school_dest.json"))).apply {
                    requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
                }
                val code = conn.responseCode
                if (code !in 200..299) { conn.disconnect(); return@runCatching false to null }
                val txt = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                if (txt.isBlank() || txt == "null") return@runCatching true to null
                val o = JSONObject(txt)
                val lat = o.optDouble("lat", 0.0); val lng = o.optDouble("lng", 0.0)
                true to (if (lat == 0.0 && lng == 0.0) null else (lat to lng))
            }.getOrDefault(false to null)
            when {
                remote != null -> {
                    saveLocalSchoolDest(appCtx, schoolId, remote.first, remote.second)
                    remote
                }
                local != null && httpOk -> {
                    cloudScope.launch { saveSchoolDestinationWithStatus(schoolId, local.first, local.second) }
                    local
                }
                else -> local
            }
        }

    suspend fun fetchAllLocations(schoolId: String): List<LiveBusLocation> = withContext(Dispatchers.IO) {
        val sk = safeKey(schoolId)
        val fetched = runCatching {
            val conn = (com.example.util.FirebaseAuthTokenHelper.openAuthenticatedConnection(URL("${baseUrl(schoolId)}.json"))).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return@runCatching null }
            val txt = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (txt.isBlank() || txt == "null") return@runCatching emptyList<LiveBusLocation>()
            val root = JSONObject(txt)
            val destObj = root.optJSONObject("_school_dest")
            val sharedDestLat = destObj?.optDouble("lat", 0.0) ?: 0.0
            val sharedDestLng = destObj?.optDouble("lng", 0.0) ?: 0.0
            if (sharedDestLat != 0.0 || sharedDestLng != 0.0) {
                _destCache.value = _destCache.value + (sk to (sharedDestLat to sharedDestLng))
            }
            buildList {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "_school_dest") continue
                    val o = root.optJSONObject(k) ?: continue
                    val dLat = if (sharedDestLat != 0.0) sharedDestLat else o.optDouble("destLat", 0.0)
                    val dLng = if (sharedDestLng != 0.0) sharedDestLng else o.optDouble("destLng", 0.0)
                    add(LiveBusLocation(
                        routeId = o.optString("routeId", k), driverName = o.optString("driverName", ""),
                        routeName = o.optString("routeName", ""), vehicleInfo = o.optString("vehicleInfo", ""),
                        latitude = o.optDouble("latitude", 0.0), longitude = o.optDouble("longitude", 0.0),
                        speedKmh = o.optDouble("speedKmh", 0.0).toFloat(), bearing = o.optDouble("bearing", 0.0).toFloat(),
                        isTrackingActive = o.optBoolean("isTrackingActive", false), phaseLabel = o.optString("phaseLabel", ""),
                        destLat = dLat, destLng = dLng, destLabel = o.optString("destLabel", "المدرسة"),
                        updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                    ))
                }
            }
        }.getOrNull()
        fetched ?: _localCache.value.filterKeys { it.startsWith("${sk}_") }.values.toList()
    }
}


class DriverLiveGpsController(context: Context) {
    private val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var listener: LocationListener? = null

    @SuppressLint("MissingPermission")
    fun start(onFix: (Location) -> Unit, onError: (String) -> Unit) {
        stop()
        try {
            val cb = object : LocationListener {
                override fun onLocationChanged(loc: Location) = onFix(loc)
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                override fun onProviderEnabled(p: String) {}
                override fun onProviderDisabled(p: String) {}
            }
            listener = cb
            val hasGps = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val hasNet = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            if (!hasGps && !hasNet) {
                onError("يرجى تشغيل خدمة الموقع (GPS) على الهاتف")
                return
            }
            if (hasGps) lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 4f, cb, Looper.getMainLooper())
            if (hasNet) lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 8f, cb, Looper.getMainLooper())
            val last = listOfNotNull(
                if (hasGps) lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null,
                if (hasNet) lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) else null
            ).maxByOrNull { it.time }
            if (last != null) onFix(last)
        } catch (e: SecurityException) {
            onError("لم يتم منح صلاحية الموقع (GPS)")
        } catch (e: Exception) {
            onError("تعذّر تشغيل GPS: ${e.message ?: "خطأ غير معروف"}")
        }
    }

    fun stop() {
        listener?.let { runCatching { lm.removeUpdates(it) } }
        listener = null
    }
}

private fun loadBundledAssetText(context: Context, path: String): String {
    return runCatching {
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrDefault("")
}

private fun buildLeafletMapHtml(context: Context): String {
    val css = loadBundledAssetText(context, "leaflet/leaflet.css")
    val js = loadBundledAssetText(context, "leaflet/leaflet.js")
        .replace("</script>", "<\\/script>", ignoreCase = true)
    if (css.isBlank() || js.isBlank()) return "MISSING:assets/leaflet"
    val tpl = """
<!DOCTYPE html>
<html dir="rtl" lang="ar">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no"/>
<style>__LEAFLET_CSS__</style>
<style>
  html,body,#map{margin:0;padding:0;width:100%;height:100vh;min-height:180px;background:#e6eef4;font-family:sans-serif;overflow:hidden;}
  .bus-wrap{position:relative;width:44px;height:44px;display:flex;align-items:center;justify-content:center;}
  .pulse{position:absolute;width:42px;height:42px;border-radius:50%;animation:p 1.8s infinite;}
  .car-badge{position:relative;width:32px;height:32px;border-radius:50%;border:2.5px solid #FDE68A;display:flex;align-items:center;justify-content:center;box-shadow:0 3px 10px rgba(0,0,0,.40);}
  .school-pin{width:34px;height:34px;border-radius:50%;background:linear-gradient(135deg,#064E3B,#0F3D5E);border:2.5px solid #FDE68A;display:flex;align-items:center;justify-content:center;box-shadow:0 3px 10px rgba(0,0,0,.45);}
  @keyframes p{0%{transform:scale(.75);opacity:.9;}100%{transform:scale(1.65);opacity:0;}}
  .leaflet-control-attribution,.leaflet-attribution-flag{display:none!important;visibility:hidden!important;}
</style>
</head>
<body>
<div id="map"></div>
<script>__LEAFLET_JS__</script>
<script>
(function(){
  function reportErr(m){
    if(window.AndroidBridge && window.AndroidBridge.onMapError){
      window.AndroidBridge.onMapError(String(m || 'خطأ غير معروف'));
    }
  }
  try {
    if(typeof L === 'undefined'){ reportErr('Leaflet غير محمّل'); return; }
    var map = L.map('map',{zoomControl:true, attributionControl:false}).setView([36.3489, 43.1577], 9);
    var osmLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19});
    var cartoLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png',{maxZoom:19});
    var satLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',{maxZoom:19});
    var satLabels = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}',{maxZoom:19});
    var tileErr = 0, loadedAny = false, switched = false, currentStyle = 'street';
    osmLayer.on('tileload', function(){ loadedAny = true; });
    osmLayer.on('tileerror', function(){
      tileErr++;
      if(tileErr === 4 && !loadedAny && !switched && currentStyle === 'street'){
        switched = true; map.removeLayer(osmLayer); cartoLayer.addTo(map);
      }
    });
    osmLayer.addTo(map);
    window.setMapLayer = function(mode){
      currentStyle = (mode === 'satellite') ? 'satellite' : 'street';
      [osmLayer, cartoLayer, satLayer, satLabels].forEach(function(l){ if(map.hasLayer(l)) map.removeLayer(l); });
      var mapEl = document.getElementById('map');
      if(currentStyle === 'satellite'){
        satLayer.addTo(map); satLabels.addTo(map);
        if(mapEl) mapEl.style.background = '#0f172a';
      } else {
        (switched ? cartoLayer : osmLayer).addTo(map);
        if(mapEl) mapEl.style.background = '#e6eef4';
      }
      setTimeout(function(){ try{ map.invalidateSize(true); }catch(e){} }, 120);
    };
    var colors = ['#059669','#0284C7','#D97706','#7C3AED','#E11D48','#0F3D5E'];
    var busMarkers = {}, trailLines = {}, trailPts = {}, routeLines = {}, colorMap = {};
    var colorIdx = 0, destMarker = null, savedDest = null, autoFollow = true, didFirstFocus = false;
    map.on('dragstart', function(){ autoFollow = false; });
    map.on('click', function(e){
      if(window.AndroidBridge && window.AndroidBridge.onMapTap) window.AndroidBridge.onMapTap(e.latlng.lat, e.latlng.lng);
    });
    function colorFor(id){
      if(!colorMap[id]){ colorMap[id] = colors[colorIdx % colors.length]; colorIdx++; }
      return colorMap[id];
    }
    function busIcon(deg, col, live){
      var halo = live ? '<div class="pulse" style="background:'+col+'55"></div>' : '';
      var svg = '<svg viewBox="0 0 24 24" width="18" height="18" fill="#FDE68A" style="transform:rotate('+(deg||0)+'deg)"><path d="M12 2L4.5 20.29l.71.71L12 18l6.79 3 .71-.71z"/></svg>';
      return L.divIcon({className:'',html:'<div class="bus-wrap">'+halo+'<div class="car-badge" style="background:'+col+'">'+svg+'</div></div>',iconSize:[44,44],iconAnchor:[22,22]});
    }
    var schoolIcon = L.divIcon({className:'',html:'<div class="school-pin"><svg viewBox="0 0 24 24" width="20" height="20" fill="none" xmlns="http://www.w3.org/2000/svg"><line x1="12" y1="1.3" x2="12" y2="4.6" stroke="#FDE68A" stroke-width="1.3" stroke-linecap="round"/><path d="M12 1.4L15.4 2.5L12 3.6Z" fill="#34D399"/><path d="M12 4.4L2.6 9.8H21.4L12 4.4Z" fill="#FDE68A"/><rect x="4.5" y="10.2" width="15" height="10.3" rx="1" fill="#FDE68A"/><circle cx="12" cy="12" r="1.1" fill="#0F3D5E"/><rect x="10.2" y="14.6" width="3.6" height="5.9" rx="0.6" fill="#0F3D5E"/><rect x="6.1" y="12.2" width="2.5" height="2.7" rx="0.4" fill="#0F3D5E"/><rect x="15.4" y="12.2" width="2.5" height="2.7" rx="0.4" fill="#0F3D5E"/></svg></div>',iconSize:[34,34],iconAnchor:[17,17]});
    window.refreshMapSize = function(){ try{ map.invalidateSize(true); }catch(e){} };
    window.setSchoolDest = function(dLat, dLng){
      if(!dLat || !dLng) return;
      savedDest = [dLat, dLng];
      if(!destMarker) destMarker = L.marker(savedDest,{icon:schoolIcon}).addTo(map).bindPopup('موقع المدرسة');
      else destMarker.setLatLng(savedDest);
      if(!didFirstFocus && Object.keys(busMarkers).length === 0){ didFirstFocus = true; map.setView(savedDest, 15); }
    };
    window.updateFleet = function(list, dLat, dLng, focusId, forceFit){
      if(dLat && dLng) window.setSchoolDest(dLat, dLng);
      var boundsPts = [];
      if(savedDest) boundsPts.push(savedDest);
      (list || []).forEach(function(b){
        if(!b.latitude || !b.longitude) return;
        var id = b.routeId || 'default';
        var col = colorFor(id);
        var pt = [b.latitude, b.longitude];
        boundsPts.push(pt);
        var lbl = (b.driverName || 'الكابتن') + (b.routeName ? ' • ' + b.routeName : '') + ' • ' + Math.round(b.speedKmh || 0) + ' كم/س';
        if(!busMarkers[id]){
          busMarkers[id] = L.marker(pt,{icon:busIcon(b.bearing, col, b.isTrackingActive)}).addTo(map).bindPopup(lbl);
          busMarkers[id].on('click', function(){
            if(window.AndroidBridge && window.AndroidBridge.onBusTap) window.AndroidBridge.onBusTap(id);
          });
        } else {
          busMarkers[id].setLatLng(pt).setIcon(busIcon(b.bearing, col, b.isTrackingActive)).setPopupContent(lbl);
        }
        var t = trailPts[id] || []; var last = t[t.length-1];
        if(!last || Math.abs(last[0]-pt[0])>0.00005 || Math.abs(last[1]-pt[1])>0.00005){
          t.push(pt); if(t.length > 120) t.shift(); trailPts[id] = t;
          if(!trailLines[id]) trailLines[id] = L.polyline(t,{color:col,weight:4,opacity:0.88}).addTo(map);
          else trailLines[id].setLatLngs(t);
        }
        if(savedDest){
          if(!routeLines[id]) routeLines[id] = L.polyline([pt, savedDest],{color:col,weight:2.8,dashArray:'7,7',opacity:0.80}).addTo(map);
          else routeLines[id].setLatLngs([pt, savedDest]);
        }
      });
      if(focusId && busMarkers[focusId] && (autoFollow || forceFit || !didFirstFocus)){
        didFirstFocus = true; map.setView(busMarkers[focusId].getLatLng(), forceFit ? 16 : Math.max(map.getZoom(), 15), {animate:true});
      } else if((!didFirstFocus || forceFit) && boundsPts.length > 0){
        didFirstFocus = true;
        if(boundsPts.length === 1) map.setView(boundsPts[0], 15, {animate:true});
        else map.fitBounds(L.latLngBounds(boundsPts), {padding:[36,36], maxZoom:16, animate:true});
      }
      setTimeout(window.refreshMapSize, 120);
    };
    window.centerOn = function(lat, lng){ autoFollow = true; if(lat && lng) map.setView([lat,lng], 16, {animate:true}); };
    window.fitAllFleet = function(){ autoFollow = true; var pts = Object.keys(busMarkers).map(function(k){return busMarkers[k].getLatLng();}); if(savedDest) pts.push(savedDest); if(pts.length===1) map.setView(pts[0],15,{animate:true}); else if(pts.length>1) map.fitBounds(L.latLngBounds(pts),{padding:[36,36],maxZoom:16,animate:true}); };
    setTimeout(window.refreshMapSize, 150); setTimeout(window.refreshMapSize, 700);
    if(window.AndroidBridge && window.AndroidBridge.onMapReady) window.AndroidBridge.onMapReady();
  } catch(err){ reportErr(err); }
})();
</script>
</body>
</html>
""".trimIndent()
    return tpl.replace("__LEAFLET_CSS__", css).replace("__LEAFLET_JS__", js)
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun LiveBusTrackingMapView(
    schoolId: String,
    preferredRouteId: String = "",
    heightDp: Int = 240,
    canSetSchoolLocation: Boolean = false,
    onMapPickedSchoolDest: ((Double, Double) -> Unit)? = null,
    overrideLocation: LiveBusLocation? = null,
    fillMaxHeight: Boolean = false,
    showAllRoutes: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val mapHtml = remember(ctx) { buildLeafletMapHtml(ctx) }
    val hasBundled = remember(mapHtml) { mapHtml.isNotBlank() && !mapHtml.startsWith("MISSING:") }
    val destCacheMap by LiveBusGpsCloudStore.destCache.collectAsState()
    var liveList by remember { mutableStateOf<List<LiveBusLocation>>(emptyList()) }
    var sharedDest by remember(schoolId) { mutableStateOf(LiveBusGpsCloudStore.loadLocalSchoolDest(ctx, schoolId)) }
    var mapStyle by remember { mutableStateOf(LiveBusGpsCloudStore.loadPreferredMapStyle(ctx)) }
    var selectedRouteId by remember(showAllRoutes, preferredRouteId) { mutableStateOf(if (showAllRoutes) "" else preferredRouteId) }
    var isFullScreen by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var mapReady by remember { mutableStateOf(false) }
    var mapError by remember { mutableStateOf<String?>(if (hasBundled) null else "ملفات الخريطة غير مضمّنة") }
    var pickMode by remember { mutableStateOf(false) }
    var destStatusType by remember { mutableStateOf(0) } // 0=none, 1=pick, 2=saved_ok, 3=warn
    var destStatusMsg by remember { mutableStateOf("") }
    var fitAllTick by remember { mutableStateOf(0) }
    val currentPickMode by rememberUpdatedState(pickMode)
    val currentCanSet by rememberUpdatedState(canSetSchoolLocation)
    val currentOnPicked by rememberUpdatedState(onMapPickedSchoolDest)
    val currentSchoolId by rememberUpdatedState(schoolId)

    LaunchedEffect(destStatusType, destStatusMsg) {
        if (destStatusType == 2) { delay(4200L); destStatusType = 0; destStatusMsg = "" }
    }
    LaunchedEffect(schoolId, overrideLocation) {
        if (schoolId.isNotBlank()) {
            LiveBusGpsCloudStore.fetchSchoolDestinationOrLocal(ctx, schoolId)?.let { sharedDest = it }
        }
        if (overrideLocation != null) return@LaunchedEffect
        while (true) {
            if (schoolId.isNotBlank()) {
                liveList = LiveBusGpsCloudStore.fetchAllLocations(schoolId)
                if (sharedDest == null) LiveBusGpsCloudStore.fetchSchoolDestinationOrLocal(ctx, schoolId)?.let { sharedDest = it }
            }
            delay(4500L)
        }
    }
    val trackedBuses = remember(overrideLocation, liveList) {
        if (overrideLocation != null && overrideLocation.hasValidCoords) listOf(overrideLocation)
        else liveList.filter { it.hasValidCoords }.sortedByDescending { it.isTrackingActive }
    }
    val busesToRender = remember(showAllRoutes, trackedBuses, selectedRouteId, preferredRouteId) {
        if (showAllRoutes) trackedBuses
        else {
            val match = if (preferredRouteId.isNotBlank()) trackedBuses.firstOrNull { it.routeId.equals(preferredRouteId, true) } else null
            listOfNotNull(match ?: trackedBuses.firstOrNull())
        }
    }
    val activeLoc = remember(showAllRoutes, selectedRouteId, busesToRender) {
        if (showAllRoutes && selectedRouteId.isNotBlank()) busesToRender.firstOrNull { it.routeId.equals(selectedRouteId, true) }
        else if (showAllRoutes) busesToRender.firstOrNull { it.isTrackingActive } ?: busesToRender.firstOrNull()
        else busesToRender.firstOrNull()
    }
    val cachedDest = remember(destCacheMap, schoolId) {
        destCacheMap.entries.firstOrNull { schoolId.isNotBlank() && it.key.contains(schoolId.take(12)) }?.value
    }
    val effectiveDestLat = sharedDest?.first ?: cachedDest?.first ?: activeLoc?.destLat?.takeIf { it != 0.0 } ?: 0.0
    val effectiveDestLng = sharedDest?.second ?: cachedDest?.second ?: activeLoc?.destLng?.takeIf { it != 0.0 } ?: 0.0
    val activeCount = remember(trackedBuses) { trackedBuses.count { it.isTrackingActive } }
    val distanceLabel = remember(activeLoc, effectiveDestLat, effectiveDestLng) {
        if (activeLoc != null && activeLoc.hasValidCoords && effectiveDestLat != 0.0 && effectiveDestLng != 0.0) {
            val km = LiveBusGpsCloudStore.distanceKm(activeLoc.latitude, activeLoc.longitude, effectiveDestLat, effectiveDestLng)
            val eta = (km / 0.42).roundToInt().coerceAtLeast(1)
            if (km < 0.15) "وصلت المركبة تقريباً" else "%.1f كم • %d د".format(Locale.US, km, eta)
        } else null
    }
    LaunchedEffect(busesToRender, effectiveDestLat, effectiveDestLng, webViewRef, mapReady, selectedRouteId, fitAllTick, mapStyle) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!mapReady) return@LaunchedEffect
        wv.evaluateJavascript("window.setMapLayer && window.setMapLayer('$mapStyle');", null)
        val arr = JSONArray()
        busesToRender.forEach { b ->
            arr.put(JSONObject().apply {
                put("routeId", b.routeId); put("driverName", b.driverName.ifBlank { "الكابتن" })
                put("routeName", b.routeName); put("latitude", b.latitude); put("longitude", b.longitude)
                put("speedKmh", b.speedKmh.toDouble()); put("bearing", b.bearing.toDouble())
                put("isTrackingActive", b.isTrackingActive); put("phaseLabel", b.phaseLabel)
            })
        }
        val focusId = if (showAllRoutes) selectedRouteId else (busesToRender.firstOrNull()?.routeId ?: "")
        val forceFit = fitAllTick > 0
        wv.evaluateJavascript("window.updateFleet && window.updateFleet($arr,$effectiveDestLat,$effectiveDestLng,${JSONObject.quote(focusId)},$forceFit);", null)
    }
    val fleetPalette = remember { listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFFD97706), Color(0xFF7C3AED), Color(0xFFE11D48), Color(0xFF0F3D5E)) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (activeCount > 0) Color(0xFF059669).copy(0.45f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = if (fillMaxHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = if (activeCount > 0) Color(0xFF059669) else Color(0xFF64748B), modifier = Modifier.size(10.dp)) {}
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            showAllRoutes && selectedRouteId.isEmpty() -> "خريطة جميع الرحلات والخطوط"
                            activeLoc?.isTrackingActive == true -> "تتبع مباشر • ${activeLoc.driverName.ifBlank { "الكابتن" }}"
                            activeLoc?.hasValidCoords == true -> "آخر موقع معروف • ${activeLoc.driverName.ifBlank { "الكابتن" }}"
                            else -> "خريطة التتبع المباشر (GPS)"
                        },
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            showAllRoutes && selectedRouteId.isEmpty() ->
                                "نشط: $activeCount • مسجل: ${trackedBuses.size} • ${if (effectiveDestLat != 0.0) "المدرسة مثبّتة" else "اضغط أيقونة المدرسة لتثبيت موقعها"}"
                            activeLoc?.hasValidCoords == true ->
                                "${LiveBusGpsCloudStore.formatAgo(activeLoc.updatedAtMillis)} • ${"%.0f".format(Locale.US, activeLoc.speedKmh)} كم/س${if (distanceLabel != null) " • $distanceLabel" else ""}"
                            else -> "بانتظار تشغيل الكابتن لبث الموقع من هاتفه"
                        },
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (trackedBuses.isNotEmpty()) {
                    IconButton(onClick = {
                        if (showAllRoutes && selectedRouteId.isEmpty()) webViewRef?.evaluateJavascript("window.fitAllFleet && window.fitAllFleet();", null)
                        else activeLoc?.let { webViewRef?.evaluateJavascript("window.centerOn && window.centerOn(${it.latitude},${it.longitude});", null) }
                    }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.MyLocation, "تركيز", tint = Color(0xFF059669), modifier = Modifier.size(18.dp)) }
                }
                if (canSetSchoolLocation) {
                    IconButton(onClick = {
                        pickMode = !pickMode
                        if (pickMode) { destStatusType = 1; destStatusMsg = "اضغط على موقع المدرسة في الخريطة لتثبيته" }
                        else { destStatusType = 0; destStatusMsg = "" }
                    }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.School, "موقع المدرسة", tint = if (pickMode) Color(0xFFD97706) else Color(0xFF0F3D5E), modifier = Modifier.size(18.dp)) }
                }
                if (!fillMaxHeight) {
                    IconButton(onClick = { isFullScreen = true }, modifier = Modifier.size(30.dp)) { Icon(Icons.Filled.OpenInFull, "تكبير", tint = Color(0xFF0F3D5E), modifier = Modifier.size(17.dp)) }
                }
            }
            if (showAllRoutes && trackedBuses.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedRouteId.isEmpty(), onClick = { selectedRouteId = ""; fitAllTick++ }, label = { Text("الكل (${trackedBuses.size})", fontSize = 10.5.sp, fontWeight = FontWeight.Bold) })
                    trackedBuses.forEachIndexed { idx, b ->
                        val col = fleetPalette[idx % fleetPalette.size]
                        FilterChip(
                            selected = selectedRouteId == b.routeId,
                            onClick = { selectedRouteId = b.routeId; fitAllTick++ },
                            leadingIcon = { Surface(shape = CircleShape, color = if (b.isTrackingActive) col else Color(0xFF94A3B8), modifier = Modifier.size(8.dp)) {} },
                            label = { Text("${b.driverName.ifBlank { "كابتن" }} (${"%.0f".format(Locale.US, b.speedKmh)} كم/س)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                    }
                }
            }
            if (destStatusType != 0 && destStatusMsg.isNotBlank()) {
                val bg = when (destStatusType) { 2 -> Color(0xFFECFDF5); 3 -> Color(0xFFFEF2F2); else -> Color(0xFFFFFBEB) }
                val fg = when (destStatusType) { 2 -> Color(0xFF065F46); 3 -> Color(0xFF991B1B); else -> Color(0xFF92400E) }
                val ic = when (destStatusType) { 2 -> Icons.Filled.CheckCircle; 3 -> Icons.Filled.Warning; else -> Icons.Filled.LocationOn }
                Surface(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), shape = RoundedCornerShape(10.dp), color = bg, border = BorderStroke(1.dp, fg.copy(0.28f))) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(ic, null, tint = fg, modifier = Modifier.size(16.dp))
                        Text(destStatusMsg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = fg)
                    }
                }
            }
            Box(modifier = (if (fillMaxHeight) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().height(heightDp.dp)).clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))) {
                if (hasBundled) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { c ->
                            WebView(c).apply {
                                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                setBackgroundColor(AndroidColor.parseColor(if (mapStyle == "satellite") "#0F172A" else "#E6EEF4"))
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.databaseEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT; settings.loadsImagesAutomatically = true
                                settings.blockNetworkImage = false; settings.blockNetworkLoads = false
                                settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                settings.userAgentString = "MadrasatiSchoolApp/1.0 (Android WebView)"
                                setOnTouchListener { v, ev ->
                                    when (ev.actionMasked) {
                                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                    false
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                                        if (cm?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                            val m = cm.message() ?: ""
                                            if (m.contains("Leaflet", true) || m.contains("SyntaxError", true) || m.contains("ReferenceError", true)) mainHandler.post { mapError = m.take(110) }
                                        }
                                        return true
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        mainHandler.post { mapReady = true; view?.evaluateJavascript("window.refreshMapSize && window.refreshMapSize();", null) }
                                    }
                                    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                        if (request?.isForMainFrame == true) mainHandler.post { mapError = "تعذّر تحميل صفحة الخريطة" }
                                    }
                                }
                                addJavascriptInterface(object {
                                    @JavascriptInterface fun onMapReady() { mainHandler.post { mapReady = true; mapError = null } }
                                    @JavascriptInterface fun onMapError(msg: String) { mainHandler.post { mapError = msg.take(110) } }
                                    @JavascriptInterface fun onBusTap(rid: String) { mainHandler.post { if (showAllRoutes) selectedRouteId = rid } }
                                    @JavascriptInterface fun onMapTap(lat: Double, lng: Double) {
                                        mainHandler.post {
                                            if (currentPickMode && currentCanSet) {
                                                pickMode = false; sharedDest = lat to lng
                                                destStatusType = 2; destStatusMsg = "تم تثبيت وحفظ موقع المدرسة"
                                                webViewRef?.evaluateJavascript("window.setSchoolDest && window.setSchoolDest($lat,$lng);", null)
                                                currentOnPicked?.invoke(lat, lng)
                                                LiveBusGpsCloudStore.persistAndSyncSchoolDestination(ctx.applicationContext, currentSchoolId, lat, lng, "المدرسة") { ok, code ->
                                                    if (!ok) { destStatusType = 3; destStatusMsg = "تم الحفظ محلياً — تعذرت المزامنة ($code)" }
                                                }
                                            }
                                        }
                                    }
                                }, "AndroidBridge")
                                loadDataWithBaseURL("https://madrasati-app.local/", mapHtml, "text/html", "UTF-8", null)
                                webViewRef = this
                            }
                        }
                    )
                }
                // زر عائم أنيق للتبديل بين الشوارع والقمر الصناعي
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFF0F3D5E).copy(0.22f))
                ) {
                    Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("street" to "شوارع", "satellite" to "قمر صناعي").forEach { (id, lbl) ->
                            val sel = mapStyle == id
                            Surface(
                                onClick = {
                                    mapStyle = id; LiveBusGpsCloudStore.savePreferredMapStyle(ctx, id)
                                    webViewRef?.evaluateJavascript("window.setMapLayer && window.setMapLayer('$id');", null)
                                },
                                shape = RoundedCornerShape(50),
                                color = if (sel) Color(0xFF064E3B) else Color.Transparent
                            ) {
                                Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(if (id == "street") Icons.Filled.Map else Icons.Filled.Layers, null, tint = if (sel) Color(0xFFFDE68A) else Color(0xFF0F3D5E), modifier = Modifier.size(13.dp))
                                    Text(lbl, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (sel) Color.White else Color(0xFF0F3D5E))
                                }
                            }
                        }
                    }
                }
                if (!mapReady && mapError == null) {
                    Surface(Modifier.align(Alignment.Center), shape = RoundedCornerShape(12.dp), color = Color.White.copy(0.92f)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF059669))
                            Text("جارٍ تحميل الخريطة...", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F3D5E))
                        }
                    }
                }
                mapError?.let { err ->
                    Surface(Modifier.align(Alignment.Center).padding(12.dp), shape = RoundedCornerShape(12.dp), color = Color(0xFFFEF2F2), border = BorderStroke(1.dp, Color(0xFFDC2626).copy(0.4f))) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("تعذّر عرض الخريطة: $err", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C))
                            TextButton(onClick = { mapError = null; mapReady = false; webViewRef?.loadDataWithBaseURL("https://madrasati-app.local/", mapHtml, "text/html", "UTF-8", null) }) {
                                Icon(Icons.Filled.Refresh, null, Modifier.size(14.dp), tint = Color(0xFF0F3D5E))
                                Spacer(Modifier.width(4.dp))
                                Text("إعادة المحاولة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F3D5E))
                            }
                        }
                    }
                }
            }
        }
    }
    if (isFullScreen) {
        Dialog(onDismissRequest = { isFullScreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(if (showAllRoutes) "متابعة جميع الرحلات على الخريطة" else "التتبع المباشر لحركة الباص", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { isFullScreen = false }) { Icon(Icons.Filled.Close, "إغلاق") }
                    }
                    LiveBusTrackingMapView(
                        schoolId = schoolId, preferredRouteId = preferredRouteId,
                        canSetSchoolLocation = canSetSchoolLocation, onMapPickedSchoolDest = onMapPickedSchoolDest,
                        overrideLocation = overrideLocation, fillMaxHeight = true, showAllRoutes = showAllRoutes,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
