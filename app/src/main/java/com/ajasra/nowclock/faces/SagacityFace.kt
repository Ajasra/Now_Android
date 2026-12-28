package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.TextAlignMode
import com.ajasra.nowclock.eink.TextBaselineMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * NOW #03 — Sagacity (2024)
 * Ported from p5/studio/faces/03_sagacity.js.
 * Driven by daily unlock/check count (from Usage Access or manual counter).
 */
object SagacityFace {

    private fun f(x: Double, y: Double): Double {
        return if (x < y) {
            -ln(12.0 - x) / ln(y)
        } else {
            ln(x - 12.0) / ln(y)
        }
    }

    private fun mapf(value: Double, start1: Double, stop1: Double, start2: Double, stop2: Double): Double {
        return start2 + (stop2 - start2) * ((value - start1) / (stop1 - start1))
    }

    private fun getY(x: Double, power: Double, x1: Double, x2: Double): Double {
        val tmpY = 100.0
        val offset1 = cos(mapf(x, x1, x2, -1.5, 1.5)) * power * 80.0
        val power2 = 1.0 - abs(mapf(x, x1, x2, -1.0, 1.0)).pow(2.0)
        val offset2 = power2 * power * 80.0
        return tmpY + (offset1 * 0.5 + offset2 * 0.5) * power2.pow(3.0)
    }

    fun computeCoeff(count: Int, targetCheck: Int = 14): Double {
        val safeTarget = targetCheck.coerceAtLeast(2).toDouble()
        val coeff = f(count.toDouble(), safeTarget)
        return if (!coeff.isFinite() || coeff.isNaN() || coeff > 2.1) 0.0 else coeff
    }

    fun getTimeOffsetMinutes(count: Int, targetCheck: Int = 14): Int {
        return (computeCoeff(count, targetCheck) * 60.0).toInt()
    }

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig) {
        eink.clear(0)
        eink.setRotation(0)

        if (config.sagacitySubFace == 0) {
            eink.drawText("NOW", 100f, 100f, 44f, 1, TextAlignMode.CENTER, TextBaselineMode.MIDDLE)
            return
        }

        val count = config.sagacityCheckCount.coerceAtLeast(0)
        val coeff = computeCoeff(count, config.sagacityTargetChecks)
        val sinPower = sin(coeff)

        // Draw logarithmic distortion curve
        for (x in 20 until 180) {
            val y = getY(x.toDouble(), sinPower, 20.0, 180.0).roundToInt()
            eink.setPixel(x, y, 1)
        }

        // Clear behind nested circles and draw 4 concentric/offset circles
        eink.fillCircle(100, 100 + (sinPower * 80.0).toInt(), 17, 0)
        for (i in 0 until 4) {
            val offset = (sinPower * 80.0 * sin(i / 3.0)).toInt()
            val y = 100 + offset
            val r = (14.0 * sin(i / 3.0)).toInt() + 1
            eink.drawCircle(100, y, r, 1)
        }

        val countStr = if (count < 10) "0$count" else "$count"
        eink.drawText(countStr, 20f, 94f, 13f, 1, TextAlignMode.LEFT, TextBaselineMode.ALPHABETIC)
    }
}
