package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.TextAlignMode
import com.ajasra.nowclock.eink.TextBaselineMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * NOW #02 — Balance (2024)
 * Ported from p5/studio/faces/02_balance.js.
 * Uses the exact 3 decoded 200x200 1-bit base bitmaps bundled in app/src/main/assets/.
 */
object BalanceFace {

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig, bases: List<ByteArray>) {
        val screen = 100
        val size = 80
        val h = state.hour
        val m = state.minute

        val darkPercent = (m / 60.0) * 0.8 + 0.1
        val whitePercent = 1.0 - darkPercent
        val offset1 = (size * darkPercent).toInt()
        val offset2 = (size * whitePercent).toInt()

        val scale1 = if (darkPercent > 0.5) 1.0 else 0.7
        val scale2 = if (darkPercent > 0.5) 0.7 else 1.0
        val minSize = 0.5

        val rot = (h / 3) % 4
        val part = if (config.balancePartOverride in 0..2) config.balancePartOverride else (h % 3)

        eink.clear(0)
        eink.setRotation(rot)
        bases.getOrNull(part)?.let { bmp ->
            eink.drawBitmap(0, 0, bmp, 200, 200, 1)
        }

        val angle = (part / 3.0) * (PI / 2.0) - (PI / 2.0)
        val xCoeff = cos(angle)
        val yCoeff = sin(angle)

        val ox1 = (offset1 * xCoeff).toInt()
        val oy1 = (offset1 * yCoeff).toInt()
        val ox2 = (offset2 * xCoeff).toInt()
        val oy2 = (offset2 * yCoeff).toInt()

        // Big circles for hours
        eink.fillCircle(screen - ox2, screen - oy2, (size * darkPercent).toInt(), 1)
        eink.fillCircle(screen + ox1, screen + oy1, max(0, (size * whitePercent).toInt() - 1), 0)

        // Small circles for minutes
        eink.fillCircle(screen - ox2, screen - oy2, (size * darkPercent * minSize * scale1).toInt(), 0)
        eink.fillCircle(screen + ox1, screen + oy1, (size * whitePercent * minSize * scale2).toInt(), 1)

        eink.drawCircle(screen, screen, size, 1)
        eink.setRotation(0)

        if (config.balanceShowQuadrant) {
            eink.drawText("Q$rot P$part", 8f, 8f, 11f, 1, TextAlignMode.LEFT, TextBaselineMode.TOP)
        }
    }
}
