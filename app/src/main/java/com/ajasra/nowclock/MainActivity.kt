package com.ajasra.nowclock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ajasra.nowclock.data.UnlockTracker
import com.ajasra.nowclock.ui.ClockScreen
import com.ajasra.nowclock.ui.SettingsScreen
import com.ajasra.nowclock.widget.WidgetScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as NowClockApp
        val prefs = app.preferences

        setContent {
            val rawConfig by prefs.config.collectAsState()
            var screen by remember { mutableStateOf("clock") }
            var refreshKey by remember { mutableIntStateOf(0) }

            val observer = remember {
                LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        refreshKey++
                    }
                }
            }
            androidx.compose.runtime.DisposableEffect(lifecycle) {
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            val hasUsage = remember(refreshKey) { UnlockTracker.hasUsageAccess(this) }
            val liveUnlocks = remember(refreshKey) {
                UnlockTracker.queryTodayUnlocks(this) ?: prefs.getLocalUnlockCount()
            }
            val effectiveConfig = remember(rawConfig, liveUnlocks) {
                if (rawConfig.sagacityUseUnlockAccess) {
                    rawConfig.copy(sagacityCheckCount = liveUnlocks)
                } else rawConfig
            }

            fun updateConfig(transform: (com.ajasra.nowclock.eink.NowConfig) -> com.ajasra.nowclock.eink.NowConfig) {
                prefs.update(transform)
                WidgetScheduler.requestRefresh(this)
            }

            if (screen == "clock") {
                ClockScreen(
                    config = effectiveConfig,
                    onToggleInvert = {
                        updateConfig { current ->
                            val curDark = current.effectiveDarkMode()
                            current.copy(useCustomDarkMode = true, customDarkMode = !curDark)
                        }
                    },
                    onOpenSettings = { screen = "settings" },
                    onOpenSleepMode = {
                        startActivity(Intent(this, SleepClockActivity::class.java))
                    }
                )
            } else {
                SettingsScreen(
                    config = effectiveConfig,
                    hasUsageAccess = hasUsage,
                    liveUnlockCount = liveUnlocks,
                    onUpdate = ::updateConfig,
                    onBack = { screen = "clock" }
                )
            }
        }
    }
}
