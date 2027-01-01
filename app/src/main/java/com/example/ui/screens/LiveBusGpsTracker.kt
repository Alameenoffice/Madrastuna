package com.example.ui.screens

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
    private val _localCache = MutableStateFlow<Map<String, LiveBusLocation>>(emptyMap())
    val localCache = _localCache.asStateFlow()

    private fun safeKey(raw: String): String {
        val cleaned = raw.trim().ifBlank { "default" }
            .replace(Regex("[.#$\\[\\]/\\s]+"), "_")
        return URLEncoder.encode(cleaned, "UTF-8")
    }

    private fun baseUrl(schoolId: String): String =
        "${FirebaseConfigConstants.DATABASE_URL.trimEnd('/')}/schools/${safeKey(schoolId)}/live_bus_locations"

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
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().apply {
                put("routeId", loc.routeId)
                put("driverName", loc.driverName)
                put("routeName", loc.routeName)
                put("vehicleInfo", loc.vehicleInfo)
                put("latitude", loc.latitude)
                put("longitude", loc.longitude)
                put("speedKmh", loc.speedKmh.toDouble())
                put("bearing", loc.bearing.toDouble())
                put("isTrackingActive", loc.isTrackingActive)
                put("phaseLabel", loc.phaseLabel)
                put("destLat", loc.destLat)
                put("destLng", loc.destLng)
                put("destLabel", loc.destLabel)
                put("updatedAtMillis", loc.updatedAtMillis)
            }.toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        }.getOrDefault(false)
    }

    suspend fun saveSchoolDestination(schoolId: String, lat: Double, lng: Double, label: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("${baseUrl(schoolId)}/_school_dest.json")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"
                    connectTimeout = 6000
                    readTimeout = 6000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                val body = JSONObject().apply {
                    put("lat", lat); put("lng", lng); put("label", label)
                    put("updatedAtMillis", System.currentTimeMillis())
                }.toString()
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val ok = conn.responseCode in 200..299
                conn.disconnect()
                ok
            }.getOrDefault(false)
        }

    suspend fun fetchSchoolDestination(schoolId: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("${baseUrl(schoolId)}/_school_dest.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return@withContext null }
            val txt = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (txt.isBlank() || txt == "null") return@withContext null
            val o = JSONObject(txt)
            val lat = o.optDouble("lat", 0.0); val lng = o.optDouble("lng", 0.0)
            if (lat == 0.0 && lng == 0.0) null else (lat to lng)
        }.getOrNull()
    }

    suspend fun fetchAllLocations(schoolId: String): List<LiveBusLocation> = withContext(Dispatchers.IO) {
        val fetched = runCatching {
            val conn = (URL("${baseUrl(schoolId)}.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            if (conn.responseCode !in 200..299) { conn.disconnect(); return@runCatching emptyList() }
            val txt = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (txt.isBlank() || txt == "null") return@runCatching emptyList()
            val root = JSONObject(txt)
            val destObj = root.optJSONObject("_school_dest")
            val sharedDestLat = destObj?.optDouble("lat", 0.0) ?: 0.0
            val sharedDestLng = destObj?.optDouble("lng", 0.0) ?: 0.0
            buildList {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "_school_dest") continue
                    val o = root.optJSONObject(k) ?: continue
                    val dLat = o.optDouble("destLat", 0.0).let { if (it != 0.0) it else sharedDestLat }
                    val dLng = o.optDouble("destLng", 0.0).let { if (it != 0.0) it else sharedDestLng }
                    add(
                        LiveBusLocation(
                            routeId = o.optString("routeId", k),
                            driverName = o.optString("driverName", ""),
                            routeName = o.optString("routeName", ""),
                            vehicleInfo = o.optString("vehicleInfo", ""),
                            latitude = o.optDouble("latitude", 0.0),
                            longitude = o.optDouble("longitude", 0.0),
                            speedKmh = o.optDouble("speedKmh", 0.0).toFloat(),
                            bearing = o.optDouble("bearing", 0.0).toFloat(),
                            isTrackingActive = o.optBoolean("isTrackingActive", false),
                            phaseLabel = o.optString("phaseLabel", ""),
                            destLat = dLat, destLng = dLng,
                            destLabel = o.optString("destLabel", "المدرسة"),
                            updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (fetched.isNotEmpty()) {
            val map = _localCache.value.toMutableMap()
            fetched.forEach { map["${safeKey(schoolId)}_${safeKey(it.routeId)}"] = it }
            _localCache.value = map
            return@withContext fetched
        }
        val prefix = "${safeKey(schoolId)}_"
        _localCache.value.filterKeys { it.startsWith(prefix) }.values.toList()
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

private fun buildLeafletMapHtml(): String = """
<!DOCTYPE html>
<html dir="rtl" lang="ar">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
  html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#e2e8f0;font-family:sans-serif;}
  .bus-wrap{position:relative;width:44px;height:44px;display:flex;align-items:center;justify-content:center;}
  .pulse{position:absolute;width:42px;height:42px;border-radius:50%;background:rgba(5,150,105,.28);animation:p 1.8s infinite;}
  .car-badge{position:relative;width:32px;height:32px;border-radius:50%;background:#064E3B;border:2.5px solid #FDE68A;display:flex;align-items:center;justify-content:center;box-shadow:0 3px 10px rgba(0,0,0,.35);}
  .school-pin{width:28px;height:28px;border-radius:50%;background:#0F3D5E;border:2.5px solid #fff;display:flex;align-items:center;justify-content:center;box-shadow:0 3px 8px rgba(0,0,0,.35);color:#FDE68A;font-size:14px;font-weight:bold;}
  @keyframes p{0%{transform:scale(.75);opacity:.9;}100%{transform:scale(1.6);opacity:0;}}
  .leaflet-control-attribution{font-size:8px!important;}
</style>
</head>
<body>
<div id="map"></div>
<script>
  var map = L.map('map',{zoomControl:true}).setView([33.3152, 44.3661], 6);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OSM'}).addTo(map);
  var busMarker = null, destMarker = null, routeLine = null, trailLine = null;
  var trailPts = [];
  var autoFollow = true;
  map.on('dragstart', function(){ autoFollow = false; });
  map.on('click', function(e){
    if(window.AndroidBridge && window.AndroidBridge.onMapTap){
      window.AndroidBridge.onMapTap(e.latlng.lat, e.latlng.lng);
    }
  });
  function busIcon(deg){
    var svg = '<svg viewBox="0 0 24 24" width="18" height="18" fill="#FDE68A" style="transform:rotate('+(deg||0)+'deg)"><path d="M12 2L4.5 20.29l.71.71L12 18l6.79 3 .71-.71z"/></svg>';
    return L.divIcon({className:'',html:'<div class="bus-wrap"><div class="pulse"></div><div class="car-badge">'+svg+'</div></div>',iconSize:[44,44],iconAnchor:[22,22]});
  }
  var schoolIcon = L.divIcon({className:'',html:'<div class="school-pin">م</div>',iconSize:[28,28],iconAnchor:[14,14]});
  window.updateBus = function(lat, lng, deg, dLat, dLng, label, forceCenter){
    if(!lat || !lng) return;
    if(!busMarker){
      busMarker = L.marker([lat,lng],{icon:busIcon(deg)}).addTo(map);
      if(label) busMarker.bindPopup(label);
      map.setView([lat,lng],15);
    } else {
      busMarker.setLatLng([lat,lng]);
      busMarker.setIcon(busIcon(deg));
      if(label) busMarker.setPopupContent(label);
      if(autoFollow || forceCenter) map.panTo([lat,lng],{animate:true,duration:0.8});
    }
    var last = trailPts[trailPts.length-1];
    if(!last || Math.abs(last[0]-lat)>0.00005 || Math.abs(last[1]-lng)>0.00005){
      trailPts.push([lat,lng]); if(trailPts.length>120) trailPts.shift();
      if(!trailLine) trailLine = L.polyline(trailPts,{color:'#059669',weight:4,opacity:0.85}).addTo(map);
      else trailLine.setLatLngs(trailPts);
    }
    if(dLat && dLng){
      if(!destMarker) destMarker = L.marker([dLat,dLng],{icon:schoolIcon}).addTo(map).bindPopup('المدرسة');
      else destMarker.setLatLng([dLat,dLng]);
      if(!routeLine) routeLine = L.polyline([[lat,lng],[dLat,dLng]],{color:'#0F3D5E',weight:3,dashArray:'7,7',opacity:0.75}).addTo(map);
      else routeLine.setLatLngs([[lat,lng],[dLat,dLng]]);
    }
  };
  window.centerBus = function(lat,lng){ autoFollow = true; if(lat && lng) map.setView([lat,lng],16,{animate:true}); };
</script>
</body>
</html>
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveBusTrackingMapView(
    schoolId: String,
    preferredRouteId: String = "",
    heightDp: Int = 240,
    canSetSchoolLocation: Boolean = false,
    onMapPickedSchoolDest: ((Double, Double) -> Unit)? = null,
    overrideLocation: LiveBusLocation? = null,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    var liveList by remember { mutableStateOf<List<LiveBusLocation>>(emptyList()) }
    var sharedDest by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var isFullScreen by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pickMode by remember { mutableStateOf(false) }
    var pickBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(schoolId, overrideLocation) {
        if (overrideLocation != null) {
            sharedDest = LiveBusGpsCloudStore.fetchSchoolDestination(schoolId)
            return@LaunchedEffect
        }
        while (true) {
            if (schoolId.isNotBlank()) {
                liveList = LiveBusGpsCloudStore.fetchAllLocations(schoolId)
                if (sharedDest == null) sharedDest = LiveBusGpsCloudStore.fetchSchoolDestination(schoolId)
            }
            delay(4500L)
        }
    }

    val activeLoc = remember(overrideLocation, liveList, preferredRouteId) {
        overrideLocation ?: run {
            if (preferredRouteId.isNotBlank()) {
                liveList.firstOrNull { it.routeId.equals(preferredRouteId, true) && it.hasValidCoords }
            } else null
        } ?: liveList.firstOrNull { it.isTrackingActive && it.hasValidCoords }
          ?: liveList.firstOrNull { it.hasValidCoords }
    }

    val effectiveDestLat = activeLoc?.destLat?.takeIf { it != 0.0 } ?: sharedDest?.first ?: 0.0
    val effectiveDestLng = activeLoc?.destLng?.takeIf { it != 0.0 } ?: sharedDest?.second ?: 0.0
    val distanceLabel = remember(activeLoc, effectiveDestLat, effectiveDestLng) {
        if (activeLoc != null && activeLoc.hasValidCoords && effectiveDestLat != 0.0 && effectiveDestLng != 0.0) {
            val km = LiveBusGpsCloudStore.distanceKm(activeLoc.latitude, activeLoc.longitude, effectiveDestLat, effectiveDestLng)
            val etaMin = (km / 0.42).roundToInt().coerceAtLeast(1) // ~25 كم/س متوسط باص مدرسي
            if (km < 0.15) "وصلت المركبة إلى الوجهة تقريباً"
            else "%.1f كم • %d د تقريباً".format(Locale.US, km, etaMin)
        } else null
    }

    LaunchedEffect(activeLoc, effectiveDestLat, effectiveDestLng, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val loc = activeLoc ?: return@LaunchedEffect
        if (!loc.hasValidCoords) return@LaunchedEffect
        val popup = (loc.driverName.ifBlank { "الكابتن" } + " • " + "%.0f كم/س".format(Locale.US, loc.speedKmh)).replace("'", "")
        wv.evaluateJavascript("window.updateBus && window.updateBus(${loc.latitude},${loc.longitude},${loc.bearing},$effectiveDestLat,$effectiveDestLng,'$popup',false);", null)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (activeLoc?.isTrackingActive == true) Color(0xFF059669).copy(0.45f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = CircleShape, color = if (activeLoc?.isTrackingActive == true) Color(0xFF059669) else Color(0xFF64748B), modifier = Modifier.size(10.dp)) {}
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when {
                            activeLoc?.isTrackingActive == true -> "تتبع مباشر • ${activeLoc.driverName.ifBlank { "الكابتن" }}"
                            activeLoc?.hasValidCoords == true -> "آخر موقع معروف • ${activeLoc.driverName.ifBlank { "الكابتن" }}"
                            else -> "خريطة التتبع المباشر (GPS)"
                        },
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            activeLoc?.hasValidCoords == true ->
                                "${LiveBusGpsCloudStore.formatAgo(activeLoc.updatedAtMillis)} • ${"%.0f".format(Locale.US, activeLoc.speedKmh)} كم/س${if (distanceLabel != null) " • $distanceLabel" else ""}"
                            else -> "بانتظار تشغيل الكابتن لبث الموقع من هاتفه"
                        },
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeLoc?.hasValidCoords == true) {
                    IconButton(onClick = {
                        webViewRef?.evaluateJavascript("window.centerBus && window.centerBus(${activeLoc.latitude},${activeLoc.longitude});", null)
                    }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.MyLocation, "تركيز على الباص", tint = Color(0xFF059669), modifier = Modifier.size(18.dp))
                    }
                }
                if (canSetSchoolLocation) {
                    IconButton(onClick = {
                        pickMode = !pickMode
                        pickBanner = if (pickMode) "اضغط على موقع المدرسة داخل الخريطة لتثبيته" else null
                    }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.School, "تحديد موقع المدرسة", tint = if (pickMode) Color(0xFFD97706) else Color(0xFF0F3D5E), modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = { isFullScreen = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.OpenInFull, "تكبير الخريطة", tint = Color(0xFF0F3D5E), modifier = Modifier.size(17.dp))
                }
            }
            pickBanner?.let {
                Text(it, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Box(Modifier.fillMaxWidth().height(heightDp.dp).clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c ->
                        WebView(c).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            webViewClient = WebViewClient()
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onMapTap(lat: Double, lng: Double) {
                                    if (pickMode && canSetSchoolLocation) {
                                        pickMode = false
                                        sharedDest = lat to lng
                                        pickBanner = "تم تثبيت موقع المدرسة ✓"
                                        onMapPickedSchoolDest?.invoke(lat, lng)
                                        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                                            LiveBusGpsCloudStore.saveSchoolDestination(schoolId, lat, lng, "المدرسة")
                                        }
                                    }
                                }
                            }, "AndroidBridge")
                            loadDataWithBaseURL("https://tile.openstreetmap.org", buildLeafletMapHtml(), "text/html", "UTF-8", null)
                            webViewRef = this
                        }
                    }
                )
            }
        }
    }

    if (isFullScreen) {
        Dialog(onDismissRequest = { isFullScreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("التتبع المباشر لحركة الباص", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { isFullScreen = false }) { Icon(Icons.Filled.Close, "إغلاق") }
                    }
                    LiveBusTrackingMapView(
                        schoolId = schoolId,
                        preferredRouteId = preferredRouteId,
                        heightDp = 620,
                        canSetSchoolLocation = canSetSchoolLocation,
                        onMapPickedSchoolDest = onMapPickedSchoolDest,
                        overrideLocation = overrideLocation,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
