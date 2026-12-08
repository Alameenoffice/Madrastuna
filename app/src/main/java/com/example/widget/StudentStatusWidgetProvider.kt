package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.SmartDesktopStatusManager
import com.example.util.SystemNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StudentStatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateSingle(context, appWidgetManager, id)
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            SmartDesktopStatusManager.refreshLiveBroadcastInBackground(appCtx)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, StudentStatusWidgetProvider::class.java))
            for (id in ids) updateSingle(context, mgr, id)
        }

        private fun updateSingle(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val snap = SmartDesktopStatusManager.readSavedSnapshot(context)
            val views = RemoteViews(context.packageName, R.layout.widget_student_status)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            if (snap.isLiveNow) {
                views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_live_card_bg)
                views.setTextViewText(R.id.widget_title, "بث مباشر: ${snap.liveRoomTitle.ifBlank { "غرفة المدرسة" }}")
                views.setTextColor(R.id.widget_title, Color.parseColor("#B91C1C"))
                val sub = if (snap.liveHostName.isNotBlank()) "المتحدث: ${snap.liveHostName} • اضغط للدخول" else "بث صوتي مباشر • اضغط للاستماع"
                views.setTextViewText(R.id.widget_subtitle, sub)
                views.setTextViewText(R.id.widget_status_badge, "● مباشر الآن")
                views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_live_broadcast)
                views.setInt(R.id.widget_status_badge, "setBackgroundResource", R.drawable.widget_badge_red)

                launchIntent.putExtra(SystemNotificationHelper.EXTRA_TARGET_SECTION, "LIVE_AUDIO_BROADCAST")
                if (snap.liveRoomId.isNotBlank()) launchIntent.putExtra(SystemNotificationHelper.EXTRA_LIVE_ROOM_ID, snap.liveRoomId)
                if (snap.liveSchoolId.isNotBlank()) launchIntent.putExtra(SystemNotificationHelper.EXTRA_LIVE_SCHOOL_ID, snap.liveSchoolId)
                launchIntent.putExtra(SystemNotificationHelper.EXTRA_AUTO_ENTER_ROOM, true)
            } else {
                views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_status_card_bg)
                views.setTextViewText(R.id.widget_title, snap.title)
                views.setTextColor(R.id.widget_title, Color.parseColor("#0A4D38"))
                views.setTextViewText(R.id.widget_subtitle, snap.subtitle)
                views.setTextViewText(R.id.widget_status_badge, snap.badgeText)
                val iconRes = when (snap.statusCode) {
                    "ABSENT" -> R.drawable.ic_launcher_absent_fg
                    "LATE" -> R.drawable.ic_launcher_late_fg
                    "EXCUSED" -> R.drawable.ic_launcher_excused_fg
                    else -> if (snap.isNewYearSeason) R.drawable.ic_launcher_newyear_fg else R.drawable.ic_launcher_foreground
                }
                val badgeBg = when (snap.statusCode) {
                    "ABSENT" -> R.drawable.widget_badge_red
                    "LATE" -> R.drawable.widget_badge_orange
                    "EXCUSED" -> R.drawable.widget_badge_blue
                    "PRESENT", "HOLIDAY" -> R.drawable.widget_badge_emerald
                    else -> if (snap.isNewYearSeason) R.drawable.widget_badge_red else R.drawable.widget_badge_slate
                }
                views.setImageViewResource(R.id.widget_icon, iconRes)
                views.setInt(R.id.widget_status_badge, "setBackgroundResource", badgeBg)
            }

            val reqCode = if (snap.isLiveNow) (snap.liveRoomId.hashCode() and 0x7FFFFFFF) + 100 else 0
            val pi = PendingIntent.getActivity(
                context, reqCode, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
