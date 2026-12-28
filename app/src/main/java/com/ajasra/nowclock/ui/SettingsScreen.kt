package com.ajasra.nowclock.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajasra.nowclock.data.UnlockTracker
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.WatchfaceId
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    config: NowConfig,
    hasUsageAccess: Boolean,
    liveUnlockCount: Int,
    onUpdate: ((NowConfig) -> NowConfig) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    DotMatrixBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xEB08090B), RoundedCornerShape(4.dp))
                    .border(1.dp, NowColors.BorderSubtle, RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoButton("← BACK", onClick = onBack)
                Text(
                    text = "SETTINGS",
                    color = NowColors.FgPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }

            // 1. Select Watchface (01 - 06)
            TelemetryPanel(title = "Watchface", tag = "SELECT 01–06") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WatchfaceId.entries.forEach { face ->
                        MonoButton(
                            label = "${face.code}  ${face.title}",
                            active = config.activeFace == face,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onUpdate { it.copy(activeFace = face, useCustomDarkMode = false) }
                            }
                        )
                    }
                }
            }

            // 2. Required info for #01 Feeling Alive
            if (config.activeFace == WatchfaceId.FEELING_ALIVE) {
                TelemetryPanel(title = "01 // Feeling Alive", tag = "BIRTHDAY") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "LIFE %", 2 to "WEEKS LEFT", 0 to "NOW").forEach { (id, lbl) ->
                            MonoButton(
                                lbl,
                                active = config.feelingAliveSubFace == id,
                                modifier = Modifier.weight(1f)
                            ) { onUpdate { it.copy(feelingAliveSubFace = id) } }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderRow(
                        label = "Birth Year",
                        valueText = config.birthYear.toString(),
                        value = config.birthYear.toFloat(),
                        valueRange = 1940f..2020f,
                        onValueChange = { v -> onUpdate { it.copy(birthYear = v.roundToInt()) } }
                    )
                    MonoSliderRow(
                        label = "Birth Month",
                        valueText = config.birthMonth.toString().padStart(2, '0'),
                        value = config.birthMonth.toFloat(),
                        valueRange = 1f..12f,
                        steps = 10,
                        onValueChange = { v -> onUpdate { it.copy(birthMonth = v.roundToInt()) } }
                    )
                    MonoSliderRow(
                        label = "Birth Day",
                        valueText = config.birthDay.toString().padStart(2, '0'),
                        value = config.birthDay.toFloat(),
                        valueRange = 1f..31f,
                        steps = 29,
                        onValueChange = { v -> onUpdate { it.copy(birthDay = v.roundToInt()) } }
                    )
                    MonoSliderRow(
                        label = "Target Weeks",
                        valueText = config.targetWeeks.toString(),
                        value = config.targetWeeks.toFloat(),
                        valueRange = 2000f..5200f,
                        onValueChange = { v -> onUpdate { it.copy(targetWeeks = (v / 50f).roundToInt() * 50) } }
                    )
                }
            }

            // 3. Required access for #03 Sagacity
            if (config.activeFace == WatchfaceId.SAGACITY) {
                TelemetryPanel(title = "03 // Sagacity", tag = "UNLOCK ACCESS") {
                    Text(
                        text = if (hasUsageAccess) {
                            "ACCESS: GRANTED  //  TODAY UNLOCKS: $liveUnlockCount"
                        } else {
                            "ACCESS: NEEDED  //  LOCAL FALLBACK: $liveUnlockCount"
                        },
                        color = if (hasUsageAccess) NowColors.FgPrimary else NowColors.FgMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoButton(
                        label = if (hasUsageAccess) "USAGE ACCESS SETTINGS" else "GRANT UNLOCK ACCESS",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { UnlockTracker.openUsageAccessSettings(context) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoToggleRow(
                        label = "Use Phone Unlocks Automatically",
                        checked = config.sagacityUseUnlockAccess,
                        onToggle = { v -> onUpdate { it.copy(sagacityUseUnlockAccess = v) } }
                    )
                    if (!config.sagacityUseUnlockAccess) {
                        Spacer(modifier = Modifier.height(6.dp))
                        MonoSliderRow(
                            label = "Daily Check Count",
                            valueText = config.sagacityCheckCount.toString(),
                            value = config.sagacityCheckCount.toFloat(),
                            valueRange = 0f..30f,
                            onValueChange = { v -> onUpdate { it.copy(sagacityCheckCount = v.roundToInt()) } }
                        )
                    }
                }
            }

            // 4. General Clock & Sleep Screen
            TelemetryPanel(title = "Display & Sleep", tag = "SYSTEM") {
                MonoToggleRow(
                    label = "24-Hour Format",
                    checked = config.is24h,
                    onToggle = { v -> onUpdate { it.copy(is24h = v) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                MonoSliderRow(
                    label = "Sleep Brightness",
                    valueText = "${(config.sleepBrightness * 100).roundToInt()}%",
                    value = config.sleepBrightness,
                    valueRange = 0.15f..1.0f,
                    onValueChange = { v -> onUpdate { it.copy(sleepBrightness = v) } }
                )
                MonoToggleRow(
                    label = "OLED Anti-Burn-In Shift",
                    checked = config.sleepAntiBurnIn,
                    onToggle = { v -> onUpdate { it.copy(sleepAntiBurnIn = v) } }
                )
                Spacer(modifier = Modifier.height(8.dp))
                MonoButton(
                    label = "SYSTEM SCREEN SAVER SETTINGS",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val intent = Intent(Settings.ACTION_DREAM_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
