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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

/**
 * Ultra-lightweight ANR-proof Foreground Service for Live Audio Broadcasts.
 * - Creates NotificationChannel and invokes startForeground() immediately with the lightest notification.
 * - Calls stopSelf() immediately inside catch(Throwable) so Android never triggers a ForegroundService ANR.
 * - Zero manual WakeLock (screen keep-awake is handled safely via WindowManager FLAG_KEEP_SCREEN_ON).
 */
class LiveAudioForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        try {
            super.onCreate()
            ensureNotificationChannel()
        } catch (_: Throwable) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            if (intent?.action == ACTION_STOP) {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            val roomTitle = intent?.getStringExtra(EXTRA_ROOM_TITLE).orEmpty()
                .ifBlank { "غرفة البث الصوتي المباشر" }
            val isSpeaker = intent?.getBooleanExtra(EXTRA_IS_SPEAKER, false) ?: false

            ensureNotificationChannel()
            val notification = buildSimpleNotification(roomTitle = roomTitle, isSpeaker = isSpeaker)
            val started = startForegroundSafely(notification = notification, isSpeaker = isSpeaker)
            if (!started) {
                stopSelf()
            }
            START_NOT_STICKY
        } catch (_: Throwable) {
            try {
                stopSelf()
            } catch (_: Throwable) {
            }
            START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        try {
            stopForegroundCompat()
        } catch (_: Throwable) {
        }
        try {
            super.onDestroy()
        } catch (_: Throwable) {
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        try {
            stopForegroundCompat()
            stopSelf()
            super.onTaskRemoved(rootIntent)
        } catch (_: Throwable) {
        }
    }

    private fun startForegroundSafely(notification: Notification, isSpeaker: Boolean): Boolean {
        val hasMicPerm = try {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val serviceType = if (isSpeaker && hasMicPerm) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                }
                startForeground(NOTIFICATION_ID, notification, serviceType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: Throwable) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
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
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildSimpleNotification(roomTitle: String, isSpeaker: Boolean): Notification {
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

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("بث صوتي مباشر: $roomTitle")
            .setContentText(if (isSpeaker) "متصل كمتحدث • اضغط للعودة" else "متصل للاستماع • اضغط للعودة")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(returnPendingIntent)
            .build()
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
            try {
                val appCtx = context.applicationContext
                val intent = Intent(appCtx, LiveAudioForegroundService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_ROOM_TITLE, roomTitle)
                    putExtra(EXTRA_IS_SPEAKER, isSpeaker)
                }
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (_: Throwable) {
            }
        }

        fun stop(context: Context) {
            try {
                val appCtx = context.applicationContext
                appCtx.stopService(Intent(appCtx, LiveAudioForegroundService::class.java))
            } catch (_: Throwable) {
            }
        }
    }
}
