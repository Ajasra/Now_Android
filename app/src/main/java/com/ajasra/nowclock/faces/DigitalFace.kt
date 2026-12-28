package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.TextAlignMode
import com.ajasra.nowclock.eink.TextBaselineMode
import com.ajasra.nowclock.eink.WatchfaceId

/**
 * Shared Watchy FACE 1 // DIGITAL utility screen.
 * Ported from p5/studio/core/digitalFace.js.
 */
object DigitalFace {
    private val BATTERY_LABELS = arrayOf("---", "--0", "-00", "000")

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig) {
        eink.clear(0)
        eink.setRotation(0)

        val displayHour = if (config.is24h) state.hour else state.hour12
        val hh = displayHour.toString().padStart(2, '0')
        val mm = state.minute.toString().padStart(2, '0')

        // Large hour & minute
        eink.drawText(hh, 70f, 85f, 44f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)
        eink.drawText(mm, 70f, 135f, 44f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)

        // AM / PM indicator
        val ampm = if (state.hour < 12) "AM" else "PM"
        eink.drawText(ampm, 90f, 160f, 11f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)

        // Battery indicator
        val battIdx = state.batteryLevel.coerceIn(0, 3)
        eink.drawText(BATTERY_LABELS[battIdx], 170f, 190f, 9f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)

        // Date + optional Sagacity offset
        val dd = state.day.toString().padStart(2, '0')
        val mo = state.month.toString().padStart(2, '0')
        var dateStr = "$dd.$mo.${state.year}"
        if (config.activeFace == WatchfaceId.SAGACITY) {
            val offset = SagacityFace.getTimeOffsetMinutes(config.sagacityCheckCount, config.sagacityTargetChecks)
            val sign = if (offset >= 0) "+" else ""
            dateStr += " $sign${offset}m"
        }
        eink.drawText(dateStr, 10f, 190f, 11f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)

        // Signature ID
        eink.drawText("S#ID: ${config.signatureId}", 10f, 20f, 11f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)
    }
}
