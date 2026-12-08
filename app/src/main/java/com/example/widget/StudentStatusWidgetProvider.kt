package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.SmartDesktopStatusManager

class StudentStatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateSingle(context, appWidgetManager, id)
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
            views.setTextViewText(R.id.widget_title, snap.title)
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
            val pi = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
