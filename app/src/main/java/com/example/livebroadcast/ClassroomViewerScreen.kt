package com.example.livebroadcast

import android.annotation.SuppressLint
import android.app.Activity
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import kotlinx.coroutines.delay
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Fullscreen
import android.content.pm.ActivityInfo
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.example.model.UserAccount
import com.example.model.UserRole
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ClassroomViewerScreen(
    schoolId: String,
    session: ClassroomLiveSession,
    currentUser: UserAccount,
    onShowAlert: (String, Boolean) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessions by ClassroomLiveStore.sessions.collectAsState()
    val liveSession = remember(sessions, session.id) { sessions.firstOrNull { it.id == session.id } ?: session }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isMuted by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableStateOf(0) }
    var showAdminStopDialog by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showFullscreenControls by remember { mutableStateOf(true) }

    LaunchedEffect(isFullscreen) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val window = activity.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullscreen) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            showFullscreenControls = true
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
            showFullscreenControls = true
        }
    }

    LaunchedEffect(isFullscreen, showFullscreenControls) {
        if (isFullscreen && showFullscreenControls) {
            delay(4000L)
            showFullscreenControls = false
        }
    }

    DisposableEffect(schoolId, session.id, currentUser.id) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        scope.launch { ClassroomLiveStore.joinAsViewer(schoolId, session.id, currentUser) }
        onDispose {
            (context as? Activity)?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            window?.let { w ->
                WindowCompat.getInsetsController(w, w.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            scope.launch { ClassroomLiveStore.leaveAsViewer(schoolId, session.id, currentUser.id) }
            runCatching { webViewRef?.destroy() }
        }
    }

    BackHandler { if (isFullscreen) isFullscreen = false else onClose() }

    val safeVideoId = remember(liveSession.youtubeBroadcastId) {
        liveSession.youtubeBroadcastId.replace(Regex("[^a-zA-Z0-9_-]"), "")
    }

    val playerHtml = remember(safeVideoId) {
        """
        <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
        <style>html,body,#player{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}</style></head>
        <body><div id="player"></div>
        <script src="https://www.youtube.com/iframe_api"></script>
        <script>
          var player;
          function onYouTubeIframeAPIReady() {
            player = new YT.Player('player', {
              videoId: '$safeVideoId',
              playerVars: { autoplay: 1, playsinline: 1, controls: 0, disablekb: 1, fs: 0, rel: 0, modestbranding: 1, iv_load_policy: 3 },
              events: { onReady: function(e) { e.target.playVideo(); } }
            });
          }
          function appSetMuted(m) { if(!player) return; if(m) player.mute(); else player.unMute(); }
          function appSetPlaying(p) { if(!player) return; if(p) player.playVideo(); else player.pauseVideo(); }
        </script></body></html>
        """.trimIndent()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (!liveSession.isLive) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.VideocamOff, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("انتهى بث هذه الحصة", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onClose) { Text("العودة") }
            }
        } else {
            key(reloadNonce) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            isLongClickable = false
                            setOnLongClickListener { true }
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                            }
                            loadDataWithBaseURL("https://www.youtube-nocookie.com", playerHtml, "text/html", "UTF-8", null)
                            webViewRef = this
                        }
                    }
                )
            }
            // طبقة عزل شفافة تمنع النقر على شعار يوتيوب وتُظهر/تُخفي أزرار التحكم عند ملء الشاشة
            Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                if (isFullscreen) showFullscreenControls = !showFullscreenControls
            })
            // علامة مائية خفيفة باسم المشاهد لحماية الخصوصية
            Text("${currentUser.fullName} • مدرستي الذكية", color = Color(0x33FFFFFF), fontSize = 12.sp, modifier = Modifier.align(Alignment.Center))

            if (!isFullscreen || showFullscreenControls) Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().then(if (isFullscreen) Modifier else Modifier.statusBarsPadding()).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp).background(Color(0x99000000), CircleShape)) {
                        Icon(Icons.Default.Close, "إغلاق", tint = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(color = Color(0xCC0F172A), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("● مباشر • ${liveSession.subject}", color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${liveSession.gradeClass} (${liveSession.sectionName}) - أ. ${liveSession.teacherName}", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
                if (currentUser.role == UserRole.ADMIN) {
                    IconButton(onClick = { showAdminStopDialog = true }, modifier = Modifier.size(40.dp).background(Color(0xCCD32F2F), CircleShape)) {
                        Icon(Icons.Default.StopCircle, "إيقاف البث", tint = Color.White)
                    }
                }
            }

            if (!isFullscreen || showFullscreenControls) Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().then(if (isFullscreen) Modifier else Modifier.navigationBarsPadding().imePadding()).padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isFullscreen) {
                    LiveBroadcastCommentsOverlay(
                        schoolId = schoolId,
                        streamKey = "video_${liveSession.id}",
                        currentUser = currentUser,
                        isVideoOverlay = true,
                        onAlert = onShowAlert
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    IconButton(onClick = {
                        isPlaying = !isPlaying
                        webViewRef?.evaluateJavascript("appSetPlaying($isPlaying);", null)
                    }, modifier = Modifier.size(48.dp).background(Color(0x99000000), CircleShape)) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "تشغيل/إيقاف", tint = Color.White)
                    }
                    IconButton(onClick = {
                        isMuted = !isMuted
                        webViewRef?.evaluateJavascript("appSetMuted($isMuted);", null)
                    }, modifier = Modifier.size(48.dp).background(Color(0x99000000), CircleShape)) {
                        Icon(if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, "الصوت", tint = Color.White)
                    }
                    IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(48.dp).background(Color(0x99000000), CircleShape)) {
                        Icon(Icons.Default.Refresh, "تحديث", tint = Color.White)
                    }
                    IconButton(
                        onClick = { isFullscreen = !isFullscreen },
                        modifier = Modifier.size(48.dp).background(if (isFullscreen) Color(0xCC0D9488) else Color(0x99000000), CircleShape)
                    ) {
                        Icon(
                            if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            if (isFullscreen) "تصغير الشاشة" else "تكبير بملء الشاشة",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        if (showAdminStopDialog) {
            AlertDialog(
                onDismissRequest = { showAdminStopDialog = false },
                title = { Text("إيقاف البث إدارياً؟") },
                text = { Text("سيتم إغلاق بث هذا الفصل فوراً من قِبل الإدارة.") },
                confirmButton = {
                    Button(onClick = {
                        showAdminStopDialog = false
                        scope.launch { ClassroomLiveStore.endClassroomBroadcast(schoolId, liveSession, currentUser.fullName); onClose() }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))) { Text("إيقاف الآن") }
                },
                dismissButton = { TextButton(onClick = { showAdminStopDialog = false }) { Text("إلغاء") } }
            )
        }
    }
}
