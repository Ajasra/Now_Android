package com.ajasra.nowclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.widget.RemoteViews
import com.ajasra.nowclock.MainActivity
import com.ajasra.nowclock.NowClockApp
import com.ajasra.nowclock.R
import com.ajasra.nowclock.data.BalanceAssets
import com.ajasra.nowclock.data.BatteryHelper
import com.ajasra.nowclock.data.UnlockTracker
import com.ajasra.nowclock.eink.AndroidTextRasterizer
import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.toAndroidBitmap
import com.ajasra.nowclock.faces.WatchfaceEngine

/**
 * Resizable Home Screen & Lock Screen (keyguard) widget rendering the active NOW watchface.
 * Tapping the widget toggles between FACE 0 // ART and FACE 1 // DIGITAL.
 */
class NowClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
        WidgetScheduler.scheduleNextTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? NowClockApp ?: return

        when (intent.action) {
            Intent.ACTION_USER_PRESENT -> {
                app.preferences.incrementLocalUnlockCount()
                refreshAll(context)
            }
            WidgetScheduler.ACTION_TOGGLE_DIGITAL -> {
                val id = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val cur = app.preferences.getWidgetDigitalMode(id)
                    app.preferences.setWidgetDigitalMode(id, !cur)
                    val mgr = AppWidgetManager.getInstance(context)
                    updateWidget(context, mgr, id)
                }
            }
            WidgetScheduler.ACTION_TICK,
            WidgetScheduler.ACTION_REFRESH_WIDGETS,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED -> {
                refreshAll(context)
                WidgetScheduler.scheduleNextTick(context)
            }
        }
    }

    private fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, NowClockWidgetProvider::class.java))
        for (id in ids) {
            updateWidget(context, mgr, id)
        }
    }

    private fun updateWidget(context: Context, mgr: AppWidgetManager, appWidgetId: Int) {
        val app = context.applicationContext as NowClockApp
        val config = UnlockTracker.resolveConfig(context, app.preferences)
        val showDigital = app.preferences.getWidgetDigitalMode(appWidgetId)
        val clockState = ClockState.now(BatteryHelper.watchyLevel(context))
        val darkMode = config.effectiveDarkMode()

        val buffer = EInkBuffer(200, 200, AndroidTextRasterizer())
        WatchfaceEngine.render(
            eink = buffer,
            face = config.activeFace,
            state = clockState,
            config = config,
            showDigital = showDigital,
            balanceBases = BalanceAssets.load(context)
        )

        // Crisp 3x nearest-neighbor upscale (600x600) so ImageView stays razor sharp on high-DPI screens
        val raw = buffer.toAndroidBitmap(darkMode)
        val scaled = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(scaled)
        val paint = Paint().apply { isFilterBitmap = false }
        canvas.drawBitmap(raw, Rect(0, 0, 200, 200), Rect(0, 0, 600, 600), paint)
        raw.recycle()

        val views = RemoteViews(context.packageName, R.layout.widget_now_clock)
        views.setImageViewBitmap(R.id.widget_watchface, scaled)
        views.setInt(R.id.widget_root, "setBackgroundColor", if (darkMode) 0xFF0D0F12.toInt() else 0xFFEEEEE8.toInt())

        // Tap toggles art <-> digital directly on the home/lock screen widget
        val toggleIntent = Intent(context, NowClockWidgetProvider::class.java).apply {
            action = WidgetScheduler.ACTION_TOGGLE_DIGITAL
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val togglePi = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_watchface, togglePi)

        // Fallback container click opens the app
        val openIntent = Intent(context, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            context,
            1000 + appWidgetId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPi)

        mgr.updateAppWidget(appWidgetId, views)
    }
}
