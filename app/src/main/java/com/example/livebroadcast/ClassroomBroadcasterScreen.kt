package com.example.livebroadcast

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.SurfaceHolder
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.video.CameraHelper
import com.pedro.library.rtmp.RtmpCamera2
import com.pedro.library.view.OpenGlView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ClassroomBroadcasterScreen(
    schoolId: String,
    session: ClassroomLiveSession,
    rtmpUrl: String,
    teacherName: String,
    currentUser: com.example.model.UserAccount? = null,
    onShowAlert: (String, Boolean) -> Unit = { _, _ -> },
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions by ClassroomLiveStore.sessions.collectAsState()
    val liveSession = remember(sessions, session.id) { sessions.firstOrNull { it.id == session.id } ?: session }

    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        hasPermissions = res[Manifest.permission.CAMERA] == true && res[Manifest.permission.RECORD_AUDIO] == true
    }
    LaunchedEffect(Unit) {
        if (!hasPermissions) permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }

    var rtmpCamera by remember { mutableStateOf<RtmpCamera2?>(null) }
    var statusText by remember { mutableStateOf("جارٍ تجهيز البث المباشر...") }
    var isConnected by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isFlashOn by remember { mutableStateOf(false) }
    var isEnding by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableStateOf(0L) }

    fun stopAndFinish(notifyCloud: Boolean) {
        if (isEnding) return
        isEnding = true
        runCatching {
            rtmpCamera?.let { cam ->
                if (cam.isStreaming) cam.stopStream()
                if (cam.isOnPreview) cam.stopPreview()
            }
        }
        scope.launch {
            if (notifyCloud) ClassroomLiveStore.endClassroomBroadcast(schoolId, liveSession, teacherName)
            onFinished()
        }
    }

    LaunchedEffect(liveSession.isLive) {
        if (!liveSession.isLive && !isEnding) {
            statusText = "تم إنهاء البث من قِبل الإدارة"
            delay(800L)
            stopAndFinish(notifyCloud = false)
        }
    }

    val maxDurationSec = (liveSession.maxDurationMinutes.coerceAtLeast(0)) * 60L
    val autoEndCtx = androidx.compose.ui.platform.LocalContext.current
    var autoEnded by remember { mutableStateOf(false) }
    LaunchedEffect(isConnected, maxDurationSec) {
        while (isConnected) {
            delay(1000L)
            elapsedSec++
            if (maxDurationSec > 0L && elapsedSec >= maxDurationSec && !autoEnded) {
                autoEnded = true
                onShowAlert("انتهت مدة الدرس المحددة (${liveSession.maxDurationMinutes} دقيقة) — تم إغلاق البث تلقائياً", false)
                stopAndFinish(true)
                break
            }
        }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            runCatching {
                rtmpCamera?.let { cam ->
                    if (cam.isStreaming) cam.stopStream()
                    if (cam.isOnPreview) cam.stopPreview()
                }
            }
        }
    }

    BackHandler { showEndConfirm = true }

    val checker = remember {
        object : ConnectChecker {
            override fun onConnectionStarted(url: String) { statusText = "جارٍ ربط الكاميرا بالبث..." }
            override fun onConnectionSuccess() { isConnected = true; statusText = "مباشر الآن" }
            override fun onConnectionFailed(reason: String) { isConnected = false; statusText = "انقطع الاتصال: إعادة المحاولة..." }
            override fun onNewBitrate(bitrate: Long) {}
            override fun onDisconnect() { isConnected = false }
            override fun onAuthError() { isConnected = false; statusText = "خطأ في مفتاح البث" }
            override fun onAuthSuccess() {}
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (!hasPermissions) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("يجب السماح بالكاميرا والميكروفون لبدء البث", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) }) { Text("منح الصلاحية") }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { stopAndFinish(true) }) { Text("إلغاء", color = Color.LightGray) }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    OpenGlView(ctx).apply {
                        val cam = RtmpCamera2(this, checker)
                        rtmpCamera = cam
                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(h: SurfaceHolder) {
                                runCatching {
                                    if (!cam.isOnPreview) cam.startPreview(CameraHelper.Facing.BACK)
                                    if (!cam.isStreaming && cam.prepareAudio(128 * 1024, 44100, true) && cam.prepareVideo(1280, 720, 1_800_000)) {
                                        cam.startStream(rtmpUrl)
                                    }
                                }
                            }
                            override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, ht: Int) {}
                            override fun surfaceDestroyed(h: SurfaceHolder) {
                                runCatching { if (cam.isStreaming) cam.stopStream(); if (cam.isOnPreview) cam.stopPreview() }
                            }
                        })
                    }
                }
            )
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    val remainingSec = if (maxDurationSec > 0L) (maxDurationSec - elapsedSec).coerceAtLeast(0L) else -1L
                    val isWarningTime = remainingSec in 1L..60L
                    val badgeColor = when {
                        !isConnected -> Color(0xCC334155)
                        isWarningTime -> Color(0xFFD97706)
                        else -> Color(0xFFD32F2F)
                    }
                    Surface(color = badgeColor, shape = RoundedCornerShape(20.dp)) {
                        val timer = if (remainingSec >= 0L) {
                            "متبقي %02d:%02d".format(remainingSec / 60, remainingSec % 60)
                        } else {
                            "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60)
                        }
                        Text(if (isConnected) "● مباشر • $timer" else statusText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Surface(color = Color(0x99000000), shape = RoundedCornerShape(20.dp)) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${liveSession.viewerCount}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Surface(color = Color(0x88000000), shape = RoundedCornerShape(10.dp)) {
                    Text("${liveSession.subject} • ${liveSession.gradeClass} (${liveSession.sectionName})", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiveBroadcastCommentsOverlay(
                    schoolId = schoolId,
                    streamKey = "video_${liveSession.id}",
                    currentUser = currentUser,
                    isVideoOverlay = true,
                    onAlert = onShowAlert
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { runCatching { rtmpCamera?.switchCamera(); isFlashOn = false } }, modifier = Modifier.size(50.dp).background(Color(0x99000000), CircleShape)) {
                        Icon(Icons.Default.Cameraswitch, "قلب الكاميرا", tint = Color.White)
                    }
                    IconButton(onClick = { rtmpCamera?.let { if (isMuted) it.enableAudio() else it.disableAudio(); isMuted = !isMuted } }, modifier = Modifier.size(50.dp).background(if (isMuted) Color(0xFFD32F2F) else Color(0x99000000), CircleShape)) {
                        Icon(if (isMuted) Icons.Default.MicOff else Icons.Default.Mic, "الميكروفون", tint = Color.White)
                    }
                    IconButton(onClick = { runCatching { rtmpCamera?.let { if (isFlashOn) it.disableLantern() else it.enableLantern(); isFlashOn = !isFlashOn } } }, modifier = Modifier.size(50.dp).background(Color(0x99000000), CircleShape)) {
                        Icon(if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff, "الفلاش", tint = Color.White)
                    }
                    Button(onClick = { showEndConfirm = true }, enabled = !isEnding, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)), shape = RoundedCornerShape(24.dp)) {
                        Icon(Icons.Default.CallEnd, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEnding) "جارٍ الإغلاق..." else "إنهاء البث", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (showEndConfirm) {
            AlertDialog(
                onDismissRequest = { showEndConfirm = false },
                title = { Text("إنهاء بث الفصل؟") },
                text = { Text("سيتم إيقاف البث المباشر وإغلاقه فوراً لدى جميع أولياء الأمور.") },
                confirmButton = { Button(onClick = { showEndConfirm = false; stopAndFinish(true) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))) { Text("نعم، إنهاء") } },
                dismissButton = { TextButton(onClick = { showEndConfirm = false }) { Text("متابعة البث") } }
            )
        }
    }
}
