package com.ajasra.nowclock.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/** Loads the 3 exact 5000-byte 200x200 1-bit base bitmaps for #02 Balance from assets/. */
object BalanceAssets {
    @Volatile
    private var cached: List<ByteArray>? = null

    fun load(context: Context): List<ByteArray> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val am = context.applicationContext.assets
            val list = (0..2).map { i ->
                am.open("balance_base_$i.bin").use { it.readBytes() }
            }
            cached = list
            return list
        }
    }
}

object BatteryHelper {
    /** Maps device battery % to Watchy's 0..3 discrete level (---, --0, -00, 000). */
    fun watchyLevel(context: Context): Int {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val intent = context.applicationContext.registerReceiver(null, filter) ?: return 3
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 100)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = (level * 100) / scale
        return when {
            pct >= 75 -> 3
            pct >= 50 -> 2
            pct >= 20 -> 1
            else -> 0
        }
    }
}
