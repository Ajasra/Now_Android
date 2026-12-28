package com.ajasra.nowclock.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import com.ajasra.nowclock.eink.NowConfig
import java.util.Calendar

/**
 * Tracks daily screen unlock count for #03 Sagacity ("access to unlock to adjust time").
 * Uses UsageStatsManager.queryEvents(KEYGUARD_HIDDEN) when Usage Access is granted (zero polling),
 * and falls back cleanly to local ACTION_USER_PRESENT counting or manual check count.
 */
object UnlockTracker {

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** Count today's KEYGUARD_HIDDEN unlock events via UsageStatsManager. */
    fun queryTodayUnlocks(context: Context): Int? {
        if (!hasUsageAccess(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        if (end <= start) return 0

        val events = usm.queryEvents(start, end)
        val event = UsageEvents.Event()
        var unlocks = 0
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) {
                unlocks++
            }
        }
        return unlocks
    }

    /** Returns the effective config with Sagacity checkCount synced to today's unlocks when enabled. */
    fun resolveConfig(context: Context, prefs: NowPreferences): NowConfig {
        val base = prefs.current()
        if (!base.sagacityUseUnlockAccess) return base
        val count = queryTodayUnlocks(context) ?: prefs.getLocalUnlockCount()
        return base.copy(sagacityCheckCount = count)
    }
}
