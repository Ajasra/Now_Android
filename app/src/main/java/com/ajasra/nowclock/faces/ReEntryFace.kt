package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * NOW #06 — Re-Entry / The return stroke (2025/2026)
 * Ported from p5/studio/faces/06b_reentry.js (matches arduino/06_Re-Entry/Now_06/ReturnStroke.h).
 * One operation per minute across a 12-hour (720-state) cycle.
 */
object ReEntryFace {
    const val CYCLE = 12 * 60
    private const val MEMORY = 60
    private const val LEFT = 16
    private const val RIGHT = 184
    private const val TOP = 60
    private const val RAIL = 136

    data class ReturnState(
        val stem: Int,
        val tip: Int,
        val complete: Boolean,
        val distance: Int
    )

    private fun xAt(minute: Int): Int = LEFT + ((RIGHT - LEFT) * minute / 60.0).roundToInt()

    fun buildCycle(firstComplete: Boolean): List<ReturnState> {
        val list = ArrayList<ReturnState>(CYCLE)
        var complete = !firstComplete
        for (i in 0 until CYCLE) {
            complete = !complete
            val h = i / 60
            val m = i % 60
            val stem = xAt(h * 5)
            val tip = xAt(m)
            val distance = abs(m - h * 5)
            list.add(ReturnState(stem, tip, complete, distance))
        }
        return list
    }

    private val cycleComplete = buildCycle(true)
    private val cycleAbsent = buildCycle(false)

    private fun traceAt(cycle: List<ReturnState>, index: Int): FloatArray {
        val trace = FloatArray(RIGHT - LEFT + 1)
        for (age in 0 until MEMORY) {
            val prev = cycle[(index - age - 1 + CYCLE) % CYCLE]
            if (!prev.complete || prev.tip == prev.stem) continue
            val deposit = (0.42 * (1.0 - age.toDouble() / MEMORY).pow(3.0)).toFloat()
            val start = min(prev.stem, prev.tip)
            val end = max(prev.stem, prev.tip)
            for (x in start..end) {
                val i = x - LEFT
                trace[i] += (1f - trace[i]) * deposit
            }
        }
        return trace
    }

    private fun drawRail(
        eink: EInkBuffer,
        scale: String,
        strength: Float,
        current: ReturnState,
        previous: ReturnState,
        trace: FloatArray?
    ) {
        val start = min(previous.stem, previous.tip)
        val end = max(previous.stem, previous.tip)
        val showRail = scale != "watch"
        if (showRail || strength > 0f) {
            for (x in LEFT..RIGHT) {
                val cut = if (current.distance == 0) {
                    abs(x - current.stem) <= 24
                } else {
                    !current.complete && previous.tip != previous.stem && x in start..end
                }
                if (showRail && !cut) eink.setPixel(x, RAIL, 1)
                if (strength > 0f && trace != null) {
                    val density = trace[x - LEFT] * strength
                    if (cut) eink.drawStochasticDustPixel(x, RAIL, density, 1)
                    for (d in 1..2) {
                        val amt = density * density * (if (d == 1) 1.15f else 0.42f)
                        eink.drawStochasticDustPixel(x, RAIL - d, amt, 1)
                        eink.drawStochasticDustPixel(x, RAIL + d, amt, 1)
                    }
                }
            }
        }
        if (scale == "watch" || scale == "bare") return
        for (m in 0..60) {
            if (m % 5 != 0 && scale != "minutes") continue
            val len = when {
                m % 15 == 0 -> 7
                m % 5 == 0 -> 4
                else -> 1
            }
            eink.fillRect(xAt(m), RAIL + 5, 1, len, 1)
        }
    }

    private fun drawMark(eink: EInkBuffer, s: ReturnState, minuteWidth: Int) {
        val origin = if (s.stem == LEFT) RIGHT else LEFT
        if (s.distance == 0) {
            // Distinction survives only as a negative of itself inside its tip.
            eink.fillRect(s.stem - 12, RAIL - 12, 25, 25, 1)
            eink.fillRect(s.stem - 7, RAIL - 7, 15, 3, 0)
            eink.fillRect(if (s.stem == LEFT) s.stem - 7 else s.stem + 5, RAIL - 7, 3, 15, 0)
            return
        }

        val reach = min(1.0, (s.distance - 1) / 4.0)
        val halfWidth = minuteWidth / 2
        val fullFoot = RAIL + if (s.complete) halfWidth else -9
        val foot = TOP + 10 + (reach * (fullFoot - TOP - 10)).roundToInt()

        eink.fillRect(min(origin, s.stem), TOP, abs(origin - s.stem) + 1, 11, 1)
        eink.fillRect(s.stem - 5, TOP, 11, foot - TOP + 1, 1)
        if (s.complete) {
            eink.fillRect(min(s.stem, s.tip), RAIL - halfWidth, abs(s.stem - s.tip) + 1, minuteWidth, 1)
        }

        // Minute cursor cut out last so centre stays readable even 1 minute from stem
        eink.fillRect(s.tip - 6, RAIL - 6, 13, 13, 1)
        val hole = if (s.complete) 1 else 4
        eink.fillRect(s.tip - hole, RAIL - hole, hole * 2 + 1, hole * 2 + 1, 0)
    }

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig) {
        eink.clear(0)
        eink.setRotation(0)

        val cycle = if (config.reentryFirstComplete) cycleComplete else cycleAbsent
        val index = ((state.hour % 12) * 60 + state.minute).coerceIn(0, CYCLE - 1)
        val strength = (config.reentryTrace.coerceIn(0, 100)) / 100f
        val trace = if (strength > 0f) traceAt(cycle, index) else null
        val prev = cycle[(index + CYCLE - 1) % CYCLE]
        val curr = cycle[index]

        drawRail(eink, config.reentryScale, strength, curr, prev, trace)
        drawMark(eink, curr, config.reentryMinuteWidth.coerceIn(3, 9))
    }
}
