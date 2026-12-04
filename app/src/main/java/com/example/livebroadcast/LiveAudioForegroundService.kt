package com.example.livebroadcast

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

/**
 * Foreground Service keeping the live audio broadcast session stable in the background
 * or when the screen locks, with a PARTIAL_WAKE_LOCK and a quick-return notification.
 *
 * Play-Policy & Android 14+ Safe:
 * - Declares foregroundServiceType="microphone|mediaPlayback" in AndroidManifest.xml.
 * - Includes FOREGROUND_SERVICE_TYPE_MICROPHONE at runtime ONLY when RECORD_AUDIO is granted,
 *   preventing SecurityException crashes for listeners who have not granted mic permission.
 */
class LiveAudioForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            releaseWakeLock()
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val roomTitle = intent?.getStringExtra(EXTRA_ROOM_TITLE).orEmpty()
            .ifBlank { "غرفة البث الصوتي المباشر" }
        val isSpeaker = intent?.getBooleanExtra(EXTRA_IS_SPEAKER, false) ?: false

        ensureNotificationChannel()
        val notification = buildBroadcastNotification(roomTitle = roomTitle, isSpeaker = isSpeaker)
        startForegroundSafely(notification = notification, isSpeaker = isSpeaker)
        acquireWakeLock()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        stopForegroundCompat()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        releaseWakeLock()
        stopForegroundCompat()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    private fun startForegroundSafely(notification: Notification, isSpeaker: Boolean) {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isSpeaker && hasMicPerm) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                }
                startForeground(NOTIFICATION_ID, notification, serviceType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            // Ultimate safe fallback to mediaPlayback only if OEM rejects microphone type
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "البث الصوتي المباشر",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "يحافظ على استمرار صوت البث المباشر بثبات أثناء الجلسة"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildBroadcastNotification(roomTitle: String, isSpeaker: Boolean): Notification {
        val returnIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val returnPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_CODE_RETURN,
            returnIntent,
            pendingFlags
        )

        val roleSubtitle = if (isSpeaker) {
            "متصل كمتحدث على المنصة • اضغط للعودة إلى الاستوديو"
        } else {
            "متصل كمستمع مباشر • اضغط للعودة إلى البث"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("بث صوتي مباشر: $roomTitle")
            .setContentText(roleSubtitle)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(returnPendingIntent)
            .build()
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "Madrasati::LiveAudioBroadcastWakeLock"
                ).apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                // Max 4-hour safety cap so wakelock can never leak permanently
                wakeLock?.acquire(4L * 60L * 60L * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    companion object {
        private const val CHANNEL_ID = "madrasati_live_audio_studio_channel"
        private const val NOTIFICATION_ID = 49201
        private const val REQUEST_CODE_RETURN = 49202
        private const val ACTION_START = "com.example.livebroadcast.ACTION_START_STUDIO"
        private const val ACTION_STOP = "com.example.livebroadcast.ACTION_STOP_STUDIO"
        private const val EXTRA_ROOM_TITLE = "extra_room_title"
        private const val EXTRA_IS_SPEAKER = "extra_is_speaker"

        fun start(context: Context, roomTitle: String, isSpeaker: Boolean) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, LiveAudioForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ROOM_TITLE, roomTitle)
                putExtra(EXTRA_IS_SPEAKER, isSpeaker)
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, LiveAudioForegroundService::class.java))
            }
        }
    }
}
