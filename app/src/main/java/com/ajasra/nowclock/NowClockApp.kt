package com.ajasra.nowclock

import android.app.Application
import com.ajasra.nowclock.data.NowPreferences
import com.ajasra.nowclock.widget.WidgetScheduler

class NowClockApp : Application() {
    lateinit var preferences: NowPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = NowPreferences(this)
        WidgetScheduler.scheduleNextTick(this)
    }
}
