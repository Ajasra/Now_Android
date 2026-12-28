package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.TextAlignMode
import com.ajasra.nowclock.eink.TextBaselineMode
import java.util.Locale

/**
 * NOW #01 — Feeling Alive (2024)
 * Ported from p5/studio/faces/01_feeling_alive.js (Arduino 365/30 approximation).
 */
object FeelingAliveFace {

    fun computeDaysPassed(state: ClockState, config: NowConfig): Int {
        val dY = (state.year - config.birthYear) * 365
        val dM = (state.month - config.birthMonth) * 30
        val dD = state.day - config.birthDay
        return dY + dM + dD
    }

    fun computeLifeProgressPercent(passedDays: Int, targetWeeks: Int): Double {
        val maxDays = targetWeeks.coerceAtLeast(1) * 7.0
        val progress = (passedDays * 100.0) / maxDays
        return progress.coerceIn(0.0, 100.0)
    }

    fun computeWeeksLeft(passedDays: Int, targetWeeks: Int): Int {
        return targetWeeks - (passedDays / 7)
    }

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig) {
        eink.clear(0)
        eink.setRotation(0)
        val passed = computeDaysPassed(state, config)

        when (config.feelingAliveSubFace) {
            0 -> {
                eink.drawText("NOW", 100f, 100f, 44f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
            }
            2 -> {
                val left = computeWeeksLeft(passed, config.targetWeeks)
                eink.drawText("WEEKS", 100f, 56f, 32f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
                eink.drawText(left.toString(), 100f, 102f, 32f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
                eink.drawText("LEFT", 100f, 148f, 32f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
            }
            else -> {
                val progress = computeLifeProgressPercent(passed, config.targetWeeks)
                val formatted = String.format(Locale.US, "%.2f%%", progress)
                eink.drawText("LIFE", 100f, 56f, 32f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
                eink.drawText(formatted, 100f, 102f, 32f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
                eink.drawText("PASSED", 100f, 148f, 32f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
            }
        }
    }
}
