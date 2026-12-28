package com.ajasra.nowclock.eink

import java.util.Calendar

enum class WatchfaceId(
    val code: String,
    val title: String,
    val year: String,
    val subtitle: String,
    val defaultDarkMode: Boolean
) {
    FEELING_ALIVE("01", "Feeling Alive", "2024", "4000 Weeks Mortality", false),
    BALANCE("02", "Balance", "2024", "Dual-Circle Harmonic", true),
    SAGACITY("03", "Sagacity", "2024", "Logarithmic Time Distortion", false),
    AION("04", "Aion", "2024", "Order <-> Entropy 4x4 Grid", false),
    SPACETIMEMATTERING("05", "Spacetimemattering", "2024", "Angular Line Interference", false),
    REENTRY("06", "Re-Entry", "2026", "The Return Stroke", true);

    companion object {
        fun fromCode(code: String?): WatchfaceId =
            entries.firstOrNull { it.code == code } ?: REENTRY
    }
}

data class ClockState(
    val hour: Int,       // 0..23
    val minute: Int,     // 0..59
    val second: Int,     // 0..59
    val day: Int,        // 1..31
    val month: Int,      // 1..12
    val year: Int,
    val dayOfYear: Int,  // 1..366
    val batteryLevel: Int = 3 // 0..3 matching Watchy
) {
    val hour12: Int
        get() {
            val h = hour % 12
            return if (h == 0) 12 else h
        }

    companion object {
        fun now(batteryLevel: Int = 3): ClockState {
            val cal = Calendar.getInstance()
            return fromCalendar(cal, batteryLevel)
        }

        fun fromCalendar(cal: Calendar, batteryLevel: Int = 3): ClockState = ClockState(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND),
            day = cal.get(Calendar.DAY_OF_MONTH),
            month = cal.get(Calendar.MONTH) + 1,
            year = cal.get(Calendar.YEAR),
            dayOfYear = cal.get(Calendar.DAY_OF_YEAR),
            batteryLevel = batteryLevel.coerceIn(0, 3)
        )
    }
}

/** All user-configurable settings that drive the 6 watchfaces & digital screen. */
data class NowConfig(
    val activeFace: WatchfaceId = WatchfaceId.REENTRY,
    val useCustomDarkMode: Boolean = false,
    val customDarkMode: Boolean = true,
    val is24h: Boolean = true,
    val signatureId: String = "3BF3EDE3",

    // #01 Feeling Alive
    val feelingAliveSubFace: Int = 1, // 0: NOW, 1: LIFE %, 2: WEEKS LEFT
    val birthYear: Int = 1988,
    val birthMonth: Int = 5,
    val birthDay: Int = 10,
    val targetWeeks: Int = 4000,

    // #02 Balance
    val balancePartOverride: Int = -1, // -1 = auto (h % 3), 0..2
    val balanceShowQuadrant: Boolean = false,

    // #03 Sagacity
    val sagacitySubFace: Int = 1, // 0: NOW, 1: Curve
    val sagacityTargetChecks: Int = 14,
    val sagacityCheckCount: Int = 8,
    val sagacityUseUnlockAccess: Boolean = true,

    // #04 Aion
    val aionMovement: Float = 0.0f,
    val aionShowGridCircles: Boolean = true,

    // #05 Spacetimemattering
    val stmAngleOverride: Int = -1, // -1 = auto
    val stmHourLineWidth: Int = 3,
    val stmMinuteLineWidth: Int = 1,

    // #06 Re-Entry (06b return stroke)
    val reentryMinuteWidth: Int = 5, // 3, 5, 7, 9
    val reentryTrace: Int = 0,       // 0..100
    val reentryScale: String = "watch", // watch | bare | hours | minutes
    val reentryFirstComplete: Boolean = true,

    // Sleep / OLED Clock
    val sleepBrightness: Float = 0.65f,
    val sleepAntiBurnIn: Boolean = true
) {
    fun effectiveDarkMode(face: WatchfaceId = activeFace): Boolean =
        if (useCustomDarkMode) customDarkMode else face.defaultDarkMode
}
