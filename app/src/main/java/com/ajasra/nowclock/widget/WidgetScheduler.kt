package com.ajasra.nowclock.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object WidgetScheduler {
    const val ACTION_TICK = "com.ajasra.nowclock.ACTION_TICK"
    const val ACTION_TOGGLE_DIGITAL = "com.ajasra.nowclock.ACTION_TOGGLE_DIGITAL"
    const val ACTION_REFRESH_WIDGETS = "com.ajasra.nowclock.ACTION_REFRESH_WIDGETS"

    /** Schedules an alarm at the next exact minute boundary (:00.050s). */
    fun scheduleNextTick(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, NowClockWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NowClockWidgetProvider::class.java).apply {
            action = ACTION_TICK
        }
        val pi = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 50)
        }
        val triggerAt = cal.timeInMillis

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi)
        }
    }

    fun requestRefresh(context: Context) {
        val intent = Intent(context, NowClockWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        context.sendBroadcast(intent)
        scheduleNextTick(context)
    }
}
