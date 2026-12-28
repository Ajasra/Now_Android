package com.ajasra.nowclock.data

import android.content.Context
import android.content.SharedPreferences
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.WatchfaceId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

class NowPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("now_clock_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(readConfig())
    val config: StateFlow<NowConfig> = _config.asStateFlow()

    fun current(): NowConfig = _config.value

    fun update(transform: (NowConfig) -> NowConfig) {
        val next = transform(_config.value)
        writeConfig(next)
        _config.value = next
    }

    fun getWidgetDigitalMode(appWidgetId: Int): Boolean =
        prefs.getBoolean("widget_digital_$appWidgetId", false)

    fun setWidgetDigitalMode(appWidgetId: Int, digital: Boolean) {
        prefs.edit().putBoolean("widget_digital_$appWidgetId", digital).apply()
    }

    fun incrementLocalUnlockCount(): Int {
        val todayKey = todayKey()
        val storedDay = prefs.getInt("unlock_day_key", -1)
        val count = if (storedDay == todayKey) {
            prefs.getInt("unlock_local_count", 0) + 1
        } else {
            1
        }
        prefs.edit()
            .putInt("unlock_day_key", todayKey)
            .putInt("unlock_local_count", count)
            .apply()
        return count
    }

    fun getLocalUnlockCount(): Int {
        return if (prefs.getInt("unlock_day_key", -1) == todayKey()) {
            prefs.getInt("unlock_local_count", 0)
        } else 0
    }

    private fun todayKey(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    private fun readConfig(): NowConfig {
        return NowConfig(
            activeFace = WatchfaceId.fromCode(prefs.getString("active_face", WatchfaceId.REENTRY.code)),
            useCustomDarkMode = prefs.getBoolean("use_custom_dark", false),
            customDarkMode = prefs.getBoolean("custom_dark", true),
            is24h = prefs.getBoolean("is_24h", true),
            signatureId = prefs.getString("signature_id", "3BF3EDE3") ?: "3BF3EDE3",

            feelingAliveSubFace = prefs.getInt("fa_sub_face", 1),
            birthYear = prefs.getInt("birth_year", 1988),
            birthMonth = prefs.getInt("birth_month", 5),
            birthDay = prefs.getInt("birth_day", 10),
            targetWeeks = prefs.getInt("target_weeks", 4000),

            balancePartOverride = prefs.getInt("bal_part_override", -1),
            balanceShowQuadrant = prefs.getBoolean("bal_show_quadrant", false),

            sagacitySubFace = prefs.getInt("sag_sub_face", 1),
            sagacityTargetChecks = prefs.getInt("sag_target_checks", 14),
            sagacityCheckCount = prefs.getInt("sag_check_count", 8),
            sagacityUseUnlockAccess = prefs.getBoolean("sag_use_unlock", true),

            aionMovement = prefs.getFloat("aion_movement", 0.0f),
            aionShowGridCircles = prefs.getBoolean("aion_show_circles", true),

            stmAngleOverride = prefs.getInt("stm_angle_override", -1),
            stmHourLineWidth = prefs.getInt("stm_hour_lw", 3),
            stmMinuteLineWidth = prefs.getInt("stm_min_lw", 1),

            reentryMinuteWidth = prefs.getInt("re_min_width", 5),
            reentryTrace = prefs.getInt("re_trace", 0),
            reentryScale = prefs.getString("re_scale", "watch") ?: "watch",
            reentryFirstComplete = prefs.getBoolean("re_first_complete", true),

            sleepBrightness = prefs.getFloat("sleep_brightness", 0.65f),
            sleepAntiBurnIn = prefs.getBoolean("sleep_anti_burn_in", true)
        )
    }

    private fun writeConfig(c: NowConfig) {
        prefs.edit()
            .putString("active_face", c.activeFace.code)
            .putBoolean("use_custom_dark", c.useCustomDarkMode)
            .putBoolean("custom_dark", c.customDarkMode)
            .putBoolean("is_24h", c.is24h)
            .putString("signature_id", c.signatureId)
            .putInt("fa_sub_face", c.feelingAliveSubFace)
            .putInt("birth_year", c.birthYear)
            .putInt("birth_month", c.birthMonth)
            .putInt("birth_day", c.birthDay)
            .putInt("target_weeks", c.targetWeeks)
            .putInt("bal_part_override", c.balancePartOverride)
            .putBoolean("bal_show_quadrant", c.balanceShowQuadrant)
            .putInt("sag_sub_face", c.sagacitySubFace)
            .putInt("sag_target_checks", c.sagacityTargetChecks)
            .putInt("sag_check_count", c.sagacityCheckCount)
            .putBoolean("sag_use_unlock", c.sagacityUseUnlockAccess)
            .putFloat("aion_movement", c.aionMovement)
            .putBoolean("aion_show_circles", c.aionShowGridCircles)
            .putInt("stm_angle_override", c.stmAngleOverride)
            .putInt("stm_hour_lw", c.stmHourLineWidth)
            .putInt("stm_min_lw", c.stmMinuteLineWidth)
            .putInt("re_min_width", c.reentryMinuteWidth)
            .putInt("re_trace", c.reentryTrace)
            .putString("re_scale", c.reentryScale)
            .putBoolean("re_first_complete", c.reentryFirstComplete)
            .putFloat("sleep_brightness", c.sleepBrightness)
            .putBoolean("sleep_anti_burn_in", c.sleepAntiBurnIn)
            .apply()
    }
}
