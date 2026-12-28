package com.ajasra.nowclock.faces

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.WatchfaceId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Native high-resolution anti-aliased vector renderer for all 6 NOW watchfaces + Digital screen.
 * Preserves the exact 200x200 geometry, formulas, and polarity of F:\01_PROJECTS\331_NOW\p5\studio
 * without 1-bit E-Ink pixelation.
 */
object VectorWatchfaceRenderer {
    private val BATTERY_LABELS = arrayOf("---", "--0", "-00", "000")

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

    fun renderToBitmap(
        sizePx: Int,
        face: WatchfaceId,
        state: ClockState,
        config: NowConfig,
        showDigital: Boolean,
        darkMode: Boolean,
        oledMode: Boolean = false,
        dimFactor: Float = 1.0f
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(128)
        val bmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        render(canvas, safeSize.toFloat(), face, state, config, showDigital, darkMode, oledMode, dimFactor)
        return bmp
    }

    fun render(
        canvas: Canvas,
        sizePx: Float,
        face: WatchfaceId,
        state: ClockState,
        config: NowConfig,
        showDigital: Boolean,
        darkMode: Boolean,
        oledMode: Boolean = false,
        dimFactor: Float = 1.0f
    ) {
        val bgColor: Int
        val inkColor: Int
        if (oledMode) {
            val level = (dimFactor.coerceIn(0.15f, 1.0f) * 255f).roundToInt()
            bgColor = Color.BLACK
            inkColor = Color.argb(255, level, level, level)
        } else if (darkMode) {
            bgColor = 0xFF0D0F12.toInt()
            inkColor = Color.WHITE
        } else {
            bgColor = 0xFFEEEEE8.toInt()
            inkColor = Color.BLACK
        }

        val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val inkFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.FILL
        }
        val inkStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = Typeface.MONOSPACE
            isSubpixelText = true
        }

        canvas.drawColor(bgColor)
        canvas.save()
        val scale = sizePx / 200f
        canvas.scale(scale, scale)

        if (showDigital) {
            renderDigital(canvas, state, config, textPaint)
        } else {
            when (face) {
                WatchfaceId.FEELING_ALIVE -> renderFeelingAlive(canvas, state, config, textPaint)
                WatchfaceId.BALANCE -> renderBalance(canvas, state, config, bgFill, inkFill, inkStroke, textPaint)
                WatchfaceId.SAGACITY -> renderSagacity(canvas, config, bgFill, inkStroke, textPaint)
                WatchfaceId.AION -> renderAion(canvas, state, config, bgFill, inkFill, inkStroke)
                WatchfaceId.SPACETIMEMATTERING -> renderSpacetimemattering(canvas, state, config, inkStroke)
                WatchfaceId.REENTRY -> renderReEntry(canvas, state, config, bgFill, inkFill)
            }
        }

        canvas.restore()
    }

    private fun drawCenteredText(canvas: Canvas, text: String, x: Float, y: Float, size: Float, paint: Paint) {
        paint.textSize = size
        paint.textAlign = Paint.Align.CENTER
        val fm = paint.fontMetrics
        val baseline = y - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, x, baseline, paint)
    }

    // ---- Shared FACE 1 // DIGITAL ----
    private fun renderDigital(canvas: Canvas, state: ClockState, config: NowConfig, textPaint: Paint) {
        val displayHour = if (config.is24h) state.hour else state.hour12
        val hh = displayHour.toString().padStart(2, '0')
        val mm = state.minute.toString().padStart(2, '0')

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 44f
        canvas.drawText(hh, 70f, 85f, textPaint)
        canvas.drawText(mm, 70f, 135f, textPaint)

        textPaint.textSize = 11f
        canvas.drawText(if (state.hour < 12) "AM" else "PM", 90f, 160f, textPaint)

        textPaint.textSize = 9f
        val batt = BATTERY_LABELS[state.batteryLevel.coerceIn(0, 3)]
        canvas.drawText(batt, 170f, 190f, textPaint)

        val dd = state.day.toString().padStart(2, '0')
        val mo = state.month.toString().padStart(2, '0')
        var dateStr = "$dd.$mo.${state.year}"
        if (config.activeFace == WatchfaceId.SAGACITY) {
            val offset = SagacityFace.getTimeOffsetMinutes(config.sagacityCheckCount, config.sagacityTargetChecks)
            val sign = if (offset >= 0) "+" else ""
            dateStr += " $sign${offset}m"
        }
        textPaint.textSize = 11f
        canvas.drawText(dateStr, 10f, 190f, textPaint)
        canvas.drawText("S#ID: ${config.signatureId}", 10f, 20f, textPaint)
    }

    // ---- #01 Feeling Alive ----
    private fun renderFeelingAlive(canvas: Canvas, state: ClockState, config: NowConfig, textPaint: Paint) {
        val passed = FeelingAliveFace.computeDaysPassed(state, config)
        when (config.feelingAliveSubFace) {
            0 -> drawCenteredText(canvas, "NOW", 100f, 100f, 44f, textPaint)
            2 -> {
                val left = FeelingAliveFace.computeWeeksLeft(passed, config.targetWeeks)
                drawCenteredText(canvas, "WEEKS", 100f, 56f, 32f, textPaint)
                drawCenteredText(canvas, left.toString(), 100f, 102f, 32f, textPaint)
                drawCenteredText(canvas, "LEFT", 100f, 148f, 32f, textPaint)
            }
            else -> {
                val pct = FeelingAliveFace.computeLifeProgressPercent(passed, config.targetWeeks)
                val formatted = String.format(Locale.US, "%.2f%%", pct)
                drawCenteredText(canvas, "LIFE", 100f, 56f, 32f, textPaint)
                drawCenteredText(canvas, formatted, 100f, 102f, 32f, textPaint)
                drawCenteredText(canvas, "PASSED", 100f, 148f, 32f, textPaint)
            }
        }
    }

    // ---- #02 Balance (smooth vector semicircle matching BASES_B64 exactly) ----
    private fun renderBalance(
        canvas: Canvas,
        state: ClockState,
        config: NowConfig,
        bgFill: Paint,
        inkFill: Paint,
        inkStroke: Paint,
        textPaint: Paint
    ) {
        val screen = 100f
        val size = 80f
        val h = state.hour
        val m = state.minute

        val darkPercent = (m / 60.0) * 0.8 + 0.1
        val whitePercent = 1.0 - darkPercent
        val offset1 = (size * darkPercent).toFloat()
        val offset2 = (size * whitePercent).toFloat()

        val scale1 = if (darkPercent > 0.5) 1.0 else 0.7
        val scale2 = if (darkPercent > 0.5) 0.7 else 1.0
        val minSize = 0.5

        val rot = (h / 3) % 4
        val part = if (config.balancePartOverride in 0..2) config.balancePartOverride else (h % 3)

        val angleRad = (part / 3.0) * (PI / 2.0) - (PI / 2.0)
        val startAngleDeg = (angleRad * 180.0 / PI).toFloat()
        val xCoeff = cos(angleRad).toFloat()
        val yCoeff = sin(angleRad).toFloat()

        canvas.save()
        canvas.rotate(rot * 90f, screen, screen)

        // Exact half-circle mask matching balance_base_{0,1,2}.bin
        val oval = RectF(screen - size, screen - size, screen + size, screen + size)
        canvas.drawArc(oval, startAngleDeg, 180f, true, inkFill)

        // Big harmonic circles for hours
        val c1x = screen - offset2 * xCoeff
        val c1y = screen - offset2 * yCoeff
        val c2x = screen + offset1 * xCoeff
        val c2y = screen + offset1 * yCoeff

        canvas.drawCircle(c1x, c1y, (size * darkPercent).toFloat(), inkFill)
        canvas.drawCircle(c2x, c2y, max(0f, (size * whitePercent).toFloat() - 1f), bgFill)

        // Small harmonic circles for minutes
        canvas.drawCircle(c1x, c1y, (size * darkPercent * minSize * scale1).toFloat(), bgFill)
        canvas.drawCircle(c2x, c2y, (size * whitePercent * minSize * scale2).toFloat(), inkFill)

        inkStroke.strokeWidth = 1.2f
        canvas.drawCircle(screen, screen, size, inkStroke)

        canvas.restore()

        if (config.balanceShowQuadrant) {
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 11f
            canvas.drawText("Q$rot P$part", 8f, 18f, textPaint)
        }
    }

    // ---- #03 Sagacity ----
    private fun renderSagacity(
        canvas: Canvas,
        config: NowConfig,
        bgFill: Paint,
        inkStroke: Paint,
        textPaint: Paint
    ) {
        if (config.sagacitySubFace == 0) {
            drawCenteredText(canvas, "NOW", 100f, 100f, 44f, textPaint)
            return
        }

        val count = config.sagacityCheckCount.coerceAtLeast(0)
        val coeff = SagacityFace.computeCoeff(count, config.sagacityTargetChecks)
        val sinPower = sin(coeff)

        val path = Path()
        var started = false
        var x = 20.0
        while (x <= 180.0) {
            val map15 = -1.5 + 3.0 * ((x - 20.0) / 160.0)
            val map10 = -1.0 + 2.0 * ((x - 20.0) / 160.0)
            val offset1 = cos(map15) * sinPower * 80.0
            val power2 = 1.0 - abs(map10).pow(2.0)
            val offset2 = power2 * sinPower * 80.0
            val y = 100.0 + (offset1 * 0.5 + offset2 * 0.5) * power2.pow(3.0)
            if (!started) {
                path.moveTo(x.toFloat(), y.toFloat())
                started = true
            } else {
                path.lineTo(x.toFloat(), y.toFloat())
            }
            x += 0.5
        }

        inkStroke.strokeWidth = 1.3f
        canvas.drawPath(path, inkStroke)

        // Clear behind nested circles and draw 4 smooth concentric/offset circles
        canvas.drawCircle(100f, 100f + (sinPower * 80.0).toFloat(), 17f, bgFill)
        inkStroke.strokeWidth = 1.15f
        for (i in 0 until 4) {
            val offset = (sinPower * 80.0 * sin(i / 3.0)).toFloat()
            val y = 100f + offset
            val r = (14.0 * sin(i / 3.0)).toFloat() + 1f
            canvas.drawCircle(100f, y, r, inkStroke)
        }

        val countStr = if (count < 10) "0$count" else "$count"
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 13f
        canvas.drawText(countStr, 20f, 94f, textPaint)
    }

    // ---- #04 Aion ----
    private fun renderAion(
        canvas: Canvas,
        state: ClockState,
        config: NowConfig,
        bgFill: Paint,
        inkFill: Paint,
        inkStroke: Paint
    ) {
        val totalCircles = 16
        val orderedX = DoubleArray(totalCircles)
        val orderedY = DoubleArray(totalCircles)
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                val i = row * 4 + col
                orderedX[i] = 25.0 + col * 50.0
                orderedY[i] = 25.0 + row * 50.0
            }
        }

        val randPos = Mulberry32((state.dayOfYear.toLong() * 73856093L).toInt())
        val totalHours = state.hour + state.minute / 60.0
        var t = if (totalHours <= 12.0) totalHours / 12.0 else (24.0 - totalHours) / 12.0
        t = (t + config.aionMovement.toDouble()).coerceIn(0.0, 1.0).pow(1.6)

        val px = DoubleArray(totalCircles)
        val py = DoubleArray(totalCircles)
        for (i in 0 until totalCircles) {
            val rx = 50.0 + randPos.next() * 100.0
            val ry = 50.0 + randPos.next() * 100.0
            px[i] = orderedX[i] + (rx - orderedX[i]) * t
            py[i] = orderedY[i] + (ry - orderedY[i]) * t
        }

        // Extended lines
        val numLines = min(5, state.minute / 10)
        val available = MutableList(totalCircles) { it }
        inkStroke.strokeWidth = 2.0f
        for (lineIndex in 0 until numLines) {
            if (available.size < 2) break
            val tensDigit = lineIndex + 1
            val seed = ((state.hour * 100 + tensDigit * 10 + lineIndex + state.dayOfYear).toLong() * 2654435761L).toInt()
            val rand = Mulberry32(seed)
            val c1 = available.removeAt(floor(rand.next() * available.size).toInt().coerceIn(0, available.lastIndex))
            val c2 = available.removeAt(floor(rand.next() * available.size).toInt().coerceIn(0, available.lastIndex))
            val dx = px[c2] - px[c1]
            val dy = py[c2] - py[c1]
            val len = hypot(dx, dy)
            val ux = if (len < 0.001) 0.7071 else dx / len
            val uy = if (len < 0.001) 0.7071 else dy / len
            canvas.drawLine(
                (px[c1] - ux * 400.0).toFloat(),
                (py[c1] - uy * 400.0).toFloat(),
                (px[c2] + ux * 400.0).toFloat(),
                (py[c2] + uy * 400.0).toFloat(),
                inkStroke
            )
        }

        // Filled circle flags
        val filled = BooleanArray(totalCircles)
        val fRand = Mulberry32(((state.hour + state.dayOfYear).toLong() * 2654435761L).toInt())
        val toFill = (if (state.hour <= 12) state.hour else 24 - state.hour).coerceIn(0, totalCircles)
        val indices = MutableList(totalCircles) { it }
        repeat(toFill) {
            filled[indices.removeAt(floor(fRand.next() * indices.size).toInt().coerceIn(0, indices.lastIndex))] = true
        }

        if (config.aionShowGridCircles) {
            val r = 5.0f
            inkStroke.strokeWidth = 1.3f
            for (i in 0 until totalCircles) {
                val cx = px[i].toFloat()
                val cy = py[i].toFloat()
                if (filled[i]) {
                    canvas.drawCircle(cx, cy, r, inkFill)
                } else {
                    canvas.drawCircle(cx, cy, r + 0.6f, bgFill)
                    canvas.drawCircle(cx, cy, r + 0.6f, inkStroke)
                }
            }
        }
    }

    // ---- #05 Spacetimemattering ----
    private fun renderSpacetimemattering(
        canvas: Canvas,
        state: ClockState,
        config: NowConfig,
        inkStroke: Paint
    ) {
        val rand = Mulberry32((state.dayOfYear.toLong() * 2654435761L).toInt())
        val dailyAngle = rand.next() * (2.0 * PI)
        val minSpacing = 10.0 + rand.next() * 10.0
        val maxSpacing = 40.0 + rand.next() * 10.0
        val minSpacing1 = 5.0 + rand.next() * 5.0
        val maxSpacing1 = 20.0 + rand.next() * 10.0
        val angle = if (config.stmAngleOverride >= 0) config.stmAngleOverride * PI / 180.0 else dailyAngle

        drawInterferenceLayer(canvas, state.hour, minSpacing, maxSpacing, 24.0, angle, config.stmHourLineWidth.toFloat(), inkStroke)
        drawInterferenceLayer(canvas, state.minute, minSpacing1, maxSpacing1, 60.0, angle, config.stmMinuteLineWidth.toFloat(), inkStroke)
    }

    private fun drawInterferenceLayer(
        canvas: Canvas,
        value: Int,
        minSpacing: Double,
        maxSpacing: Double,
        maxN: Double,
        angleOffset: Double,
        lineWidth: Float,
        inkStroke: Paint
    ) {
        val w = 200.0
        val h = 200.0
        val lineAngle = if (angleOffset == 0.0) PI / 5.0 else angleOffset
        val cosV = cos(value * PI / maxN)
        val spacing = minSpacing + (maxSpacing - minSpacing) * ((cosV + 1.0) / 2.0)

        val dx = cos(lineAngle)
        val dy = sin(lineAngle)
        val perpDx = -dy
        val perpDy = dx

        val offsets = doubleArrayOf(0.0, w * perpDx, w * perpDx + h * perpDy, h * perpDy)
        val minOffset = (offsets.minOrNull() ?: 0.0) - spacing * 2.0
        val maxOffset = (offsets.maxOrNull() ?: 0.0) + spacing * 2.0

        val valueEffect = (cos((value - maxN / 2.0) * PI / (maxN / 2.0)) + 1.0) * 0.5
        val extend = hypot(w, h) * 2.0
        val invRange = 1.0 / max(1e-6, maxOffset - minOffset)

        inkStroke.strokeWidth = lineWidth
        canvas.save()
        canvas.clipRect(0f, 0f, 200f, 200f)

        var current = minOffset
        var n = 0
        while (current < maxOffset && n < 500) {
            val posFactor = (current - minOffset) * invRange
            val mult = 1.0 + valueEffect * 0.5 * sin(posFactor * PI * 4.0)
            val actual = max(0.5, spacing * mult)

            val lx = current * perpDx
            val ly = current * perpDy
            canvas.drawLine(
                (lx - dx * extend).toFloat(),
                (ly - dy * extend).toFloat(),
                (lx + dx * extend).toFloat(),
                (ly + dy * extend).toFloat(),
                inkStroke
            )
            current += actual
            n++
        }
        canvas.restore()
    }

    // ---- #06 Re-Entry (06b return stroke — razor-sharp vector geometry) ----
    private fun renderReEntry(
        canvas: Canvas,
        state: ClockState,
        config: NowConfig,
        bgFill: Paint,
        inkFill: Paint
    ) {
        val left = 16f
        val right = 184f
        val top = 60f
        val rail = 136f

        val cycle = ReEntryFace.buildCycle(config.reentryFirstComplete)
        val index = ((state.hour % 12) * 60 + state.minute).coerceIn(0, ReEntryFace.CYCLE - 1)
        val curr = cycle[index]
        val prev = cycle[(index + ReEntryFace.CYCLE - 1) % ReEntryFace.CYCLE]

        val stem = curr.stem.toFloat()
        val tip = curr.tip.toFloat()
        val minuteWidth = config.reentryMinuteWidth.toFloat()
        val halfWidth = minuteWidth / 2f

        // Optional rail & scale ticks (Watchy default is 'watch' = omitted)
        if (config.reentryScale != "watch") {
            val startCut = min(prev.stem, prev.tip).toFloat()
            val endCut = max(prev.stem, prev.tip).toFloat()
            canvas.drawRect(left, rail - 0.5f, right + 1f, rail + 0.5f, inkFill)
            if (curr.distance == 0) {
                canvas.drawRect(stem - 24f, rail - 1f, stem + 25f, rail + 1f, bgFill)
            } else if (!curr.complete && prev.tip != prev.stem) {
                canvas.drawRect(startCut, rail - 1f, endCut + 1f, rail + 1f, bgFill)
            }
            if (config.reentryScale != "bare") {
                for (m in 0..60) {
                    if (m % 5 != 0 && config.reentryScale != "minutes") continue
                    val tx = left + ((right - left) * m / 60f)
                    val len = when {
                        m % 15 == 0 -> 7f
                        m % 5 == 0 -> 4f
                        else -> 1f
                    }
                    canvas.drawRect(tx, rail + 5f, tx + 1f, rail + 5f + len, inkFill)
                }
            }
        }

        val origin = if (curr.stem == 16) right else left
        if (curr.distance == 0) {
            // Negative coincidence mark
            canvas.drawRect(stem - 12f, rail - 12f, stem + 13f, rail + 13f, inkFill)
            canvas.drawRect(stem - 7f, rail - 7f, stem + 8f, rail - 4f, bgFill)
            val vx = if (curr.stem == 16) stem - 7f else stem + 5f
            canvas.drawRect(vx, rail - 7f, vx + 3f, rail + 8f, bgFill)
            return
        }

        val reach = min(1f, (curr.distance - 1) / 4f)
        val fullFoot = rail + if (curr.complete) halfWidth else -9f
        val foot = top + 10f + reach * (fullFoot - top - 10f)

        canvas.drawRect(min(origin, stem), top, max(origin, stem) + 1f, top + 11f, inkFill)
        canvas.drawRect(stem - 5f, top, stem + 6f, foot + 1f, inkFill)
        if (curr.complete) {
            canvas.drawRect(min(stem, tip), rail - halfWidth, max(stem, tip) + 1f, rail + halfWidth, inkFill)
        }

        // Minute cursor cut out last
        canvas.drawRect(tip - 6f, rail - 6f, tip + 7f, rail + 7f, inkFill)
        val hole = if (curr.complete) 1.5f else 4f
        canvas.drawRect(tip - hole, rail - hole, tip + hole + 1f, rail + hole + 1f, bgFill)
    }
}
