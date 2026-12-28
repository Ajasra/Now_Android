package com.ajasra.nowclock.faces

import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * NOW #05 — Spacetimemattering (2024)
 * Ported from p5/studio/faces/05_spacetimemattering.js.
 */
object SpacetimematteringFace {
    private const val W = 200.0
    private const val H = 200.0

    private data class Point(val x: Double, val y: Double)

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

    private fun mapValue(value: Double, inMin: Double, inMax: Double, outMin: Double, outMax: Double): Double =
        (value - inMin) * (outMax - outMin) / (inMax - inMin) + outMin

    private fun drawLinePatterns(
        eink: EInkBuffer,
        value: Int,
        minSpacing: Double,
        maxSpacing: Double,
        maxN: Double,
        angleOffset: Double,
        lineWidth: Int
    ) {
        val lineAngle = if (angleOffset == 0.0) PI / 5.0 else angleOffset
        val spacing = mapValue(cos(value * PI / maxN), -1.0, 1.0, minSpacing, maxSpacing)

        val dx = cos(lineAngle)
        val dy = sin(lineAngle)
        val perpDx = -dy
        val perpDy = dx

        val offsets = doubleArrayOf(
            0.0,
            W * perpDx,
            W * perpDx + H * perpDy,
            H * perpDy
        )
        var minOffset = offsets.minOrNull() ?: 0.0
        var maxOffset = offsets.maxOrNull() ?: 0.0

        val valueEffect = (cos((value - maxN / 2.0) * PI / (maxN / 2.0)) + 1.0) * 0.5
        val spacingVariationRatio = 0.5
        val padding = spacing * 2.0

        minOffset -= padding
        maxOffset += padding

        val extendDist = hypot(W, H) * 2.0
        val offsetRange = max(1e-6, maxOffset - minOffset)
        val invOffsetRange = 1.0 / offsetRange
        val dyAbs = abs(dy)
        val dxAbs = abs(dx)
        val threshold = 0.0001

        var currentOffset = minOffset
        var numLines = 0
        val maxLines = 500

        while (currentOffset < maxOffset && numLines < maxLines) {
            val posFactor = (currentOffset - minOffset) * invOffsetRange
            val spacingMult = 1.0 + valueEffect * spacingVariationRatio * sin(posFactor * PI * 4.0)
            val actualSpacing = max(0.5, spacing * spacingMult)

            val lx = currentOffset * perpDx
            val ly = currentOffset * perpDy
            val p1x = lx - dx * extendDist
            val p1y = ly - dy * extendDist
            val p2x = lx + dx * extendDist
            val p2y = ly + dy * extendDist

            val hits = ArrayList<Point>(4)
            val dySeg = p2y - p1y
            val dxSeg = p2x - p1x

            if (dyAbs > threshold) {
                val tTop = -p1y / dySeg
                if (tTop in 0.0..1.0) {
                    val x = p1x + tTop * dxSeg
                    if (x in 0.0..W) hits.add(Point(x, 0.0))
                }
                val tBot = (H - p1y) / dySeg
                if (tBot in 0.0..1.0) {
                    val x = p1x + tBot * dxSeg
                    if (x in 0.0..W) hits.add(Point(x, H))
                }
            }
            if (dxAbs > threshold) {
                val tLeft = -p1x / dxSeg
                if (tLeft in 0.0..1.0) {
                    val y = p1y + tLeft * dySeg
                    if (y in 0.0..H) hits.add(Point(0.0, y))
                }
                val tRight = (W - p1x) / dxSeg
                if (tRight in 0.0..1.0) {
                    val y = p1y + tRight * dySeg
                    if (y in 0.0..H) hits.add(Point(W, y))
                }
            }

            if (hits.size >= 2) {
                var p1 = hits[0]
                var p2 = hits[1]
                if (hits.size > 2) {
                    var maxDist = -1.0
                    for (i in hits.indices) {
                        for (j in i + 1 until hits.size) {
                            val d = hypot(hits[i].x - hits[j].x, hits[i].y - hits[j].y)
                            if (d > maxDist) {
                                maxDist = d
                                p1 = hits[i]
                                p2 = hits[j]
                            }
                        }
                    }
                }
                eink.drawLine(p1.x.toFloat(), p1.y.toFloat(), p2.x.toFloat(), p2.y.toFloat(), 1, lineWidth)
            }

            currentOffset += actualSpacing
            numLines++
        }
    }

    fun render(eink: EInkBuffer, state: ClockState, config: NowConfig) {
        eink.clear(0)
        eink.setRotation(0)

        val rand = Mulberry32((state.dayOfYear.toLong() * 2654435761L).toInt())
        val dailyAngle = rand.next() * (2.0 * PI)
        val minSpacing = 10.0 + rand.next() * 10.0
        val maxSpacing = 40.0 + rand.next() * 10.0
        val minSpacing1 = 5.0 + rand.next() * 5.0
        val maxSpacing1 = 20.0 + rand.next() * 10.0

        val activeAngle = if (config.stmAngleOverride >= 0) {
            config.stmAngleOverride * PI / 180.0
        } else {
            dailyAngle
        }

        drawLinePatterns(eink, state.hour, minSpacing, maxSpacing, 24.0, activeAngle, config.stmHourLineWidth.coerceIn(1, 5))
        drawLinePatterns(eink, state.minute, minSpacing1, maxSpacing1, 60.0, activeAngle, config.stmMinuteLineWidth.coerceIn(1, 3))
    }
}
