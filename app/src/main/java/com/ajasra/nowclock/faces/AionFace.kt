package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * NOW #04 — Aion (2024)
 * Ported from p5/studio/faces/04_aion.js.
 */
object AionFace {
    private const val GRID_WIDTH = 200.0
    private const val GRID_HEIGHT = 200.0
    private const val GRID_MARGIN = 25.0
    private const val GRID_ROWS = 4
    private const val GRID_COLS = 4
    private const val TOTAL_CIRCLES = GRID_ROWS * GRID_COLS
    private const val CIRCLE_SIZE = 10
    private const val MAX_LINES = 5

    private data class Point(val x: Double, val y: Double)
    private data class LineSeg(val x1: Double, val y1: Double, val x2: Double, val y2: Double)

    /** Exact Mulberry32 matching 04_aion.js createRng. */
    private class Mulberry32(seed: Int) {
        private var s: Long = seed.toLong() and 0xFFFFFFFFL
        init {
            if (s == 0L) s = 1L
        }

        fun next(): Double {
            s = (s + 0x6D2B79F5L) and 0xFFFFFFFFL
            var t = ((s xor (s ushr 15)) * (1L or s)) and 0xFFFFFFFFL
            t = (((t + (((t xor (t ushr 7)) * (61L or t)) and 0xFFFFFFFFL)) and 0xFFFFFFFFL) xor t) and 0xFFFFFFFFL
            val out = (t xor (t ushr 14)) and 0xFFFFFFFFL
            return out.toDouble() / 4294967296.0
        }
    }

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t

    private val orderedPositions: List<Point> = buildList {
        val spacingX = GRID_WIDTH / GRID_COLS
        val spacingY = GRID_HEIGHT / GRID_ROWS
        for (row in 0 until GRID_ROWS) {
            for (col in 0 until GRID_COLS) {
                add(Point(GRID_MARGIN + col * spacingX, GRID_MARGIN + row * spacingY))
            }
        }
    }

    private fun dailyRandomPositions(daySeed: Int): List<Point> {
        val rand = Mulberry32((daySeed.toLong() * 73856093L).toInt())
        val padding = 50.0
        return List(TOTAL_CIRCLES) {
            Point(
                padding + rand.next() * (GRID_WIDTH - 2 * padding),
                padding + rand.next() * (GRID_HEIGHT - 2 * padding)
            )
        }
    }

    private fun updateCirclePositions(
        randomPos: List<Point>,
        hours: Int,
        minutes: Int,
        movement: Double
    ): List<Point> {
        val totalHours = hours + minutes / 60.0
        var t = if (totalHours <= 12.0) totalHours / 12.0 else (24.0 - totalHours) / 12.0
        t = (t + movement).coerceIn(0.0, 1.0).pow(1.6)
        return List(TOTAL_CIRCLES) { i ->
            Point(
                lerp(orderedPositions[i].x, randomPos[i].x, t),
                lerp(orderedPositions[i].y, randomPos[i].y, t)
            )
        }
    }

    private fun lineEndpoints(p1: Point, p2: Point): LineSeg {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val len = hypot(dx, dy)
        if (len < 0.001) {
            return LineSeg(p1.x - 400.0, p1.y - 400.0, p1.x + 400.0, p1.y + 400.0)
        }
        val dirX = dx / len
        val dirY = dy / len
        val extend = 400.0
        return LineSeg(
            p1.x - dirX * extend,
            p1.y - dirY * extend,
            p2.x + dirX * extend,
            p2.y + dirY * extend
        )
    }

    private fun generateLines(circlePos: List<Point>, hours: Int, minutes: Int, daySeed: Int): List<LineSeg> {
        val targetNumLines = min(MAX_LINES, minutes / 10)
        val available = MutableList(TOTAL_CIRCLES) { it }
        val lines = mutableListOf<LineSeg>()

        for (lineIndex in 0 until targetNumLines) {
            if (available.size < 2) break
            val tensDigit = lineIndex + 1
            val seed = ((hours * 100 + tensDigit * 10 + lineIndex + daySeed).toLong() * 2654435761L).toInt()
            val rand = Mulberry32(seed)

            val idx1 = floor(rand.next() * available.size).toInt().coerceIn(0, available.lastIndex)
            val c1 = available.removeAt(idx1)

            val idx2 = floor(rand.next() * available.size).toInt().coerceIn(0, available.lastIndex)
            val c2 = available.removeAt(idx2)

            lines.add(lineEndpoints(circlePos[c1], circlePos[c2]))
        }
        return lines
    }

    private fun generateFilledCircles(hours: Int, daySeed: Int): BooleanArray {
        val filled = BooleanArray(TOTAL_CIRCLES)
        val seed = ((hours + daySeed).toLong() * 2654435761L).toInt()
        val rand = Mulberry32(seed)
        val toFill = (if (hours <= 12) hours else 24 - hours).coerceIn(0, TOTAL_CIRCLES)
        val indices = MutableList(TOTAL_CIRCLES) { it }
        repeat(toFill) {
            val pick = floor(rand.next() * indices.size).toInt().coerceIn(0, indices.lastIndex)
            filled[indices.removeAt(pick)] = true
        }
        return filled
    }

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig) {
        eink.clear(0)
        eink.setRotation(0)

        val randomPos = dailyRandomPositions(state.dayOfYear)
        val positions = updateCirclePositions(randomPos, state.hour, state.minute, config.aionMovement.toDouble())
        val lines = generateLines(positions, state.hour, state.minute, state.dayOfYear)
        val filled = generateFilledCircles(state.hour, state.dayOfYear)

        for (line in lines) {
            eink.drawLine(line.x1.toFloat(), line.y1.toFloat(), line.x2.toFloat(), line.y2.toFloat(), 1, 2)
        }

        if (config.aionShowGridCircles) {
            val r = CIRCLE_SIZE / 2
            for (i in 0 until TOTAL_CIRCLES) {
                val x = positions[i].x.roundToInt()
                val y = positions[i].y.roundToInt()
                if (filled[i]) {
                    eink.fillCircle(x, y, r, 1)
                } else {
                    eink.fillCircle(x, y, r + 1, 1)
                    eink.fillCircle(x, y, r, 0)
                }
            }
        }
    }
}
