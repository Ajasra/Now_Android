package com.ajasra.nowclock.eink

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

enum class TextAlignMode { LEFT, CENTER, RIGHT }
enum class TextBaselineMode { TOP, MIDDLE, ALPHABETIC }

interface TextRasterizer {
    fun rasterize(
        buffer: EInkBuffer,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        ink: Int,
        align: TextAlignMode,
        baseline: TextBaselineMode
    )
}

/**
 * Pure Kotlin 200x200 1-bit electrophoretic framebuffer mirroring p5/studio/core/eink.js.
 * Zero Android dependencies so all 6 watchfaces are unit-testable on the JVM.
 */
class EInkBuffer(
    val width: Int = 200,
    val height: Int = 200,
    private val textRasterizer: TextRasterizer? = null
) {
    val pixels = ByteArray(width * height) // 0 = substrate, 1 = ink
    var rotation: Int = 0
        private set

    fun setRotation(rot: Int) {
        rotation = ((rot % 4) + 4) % 4
    }

    fun clear(ink: Int = 0) {
        pixels.fill(if (ink != 0) 1 else 0)
    }

    private fun mapX(x: Int, y: Int): Int = when (rotation) {
        1 -> width - 1 - y
        2 -> width - 1 - x
        3 -> y
        else -> x
    }

    private fun mapY(x: Int, y: Int): Int = when (rotation) {
        1 -> x
        2 -> height - 1 - y
        3 -> height - 1 - x
        else -> y
    }

    fun setPixel(x: Int, y: Int, ink: Int = 1) {
        val mx = mapX(x, y)
        val my = mapY(x, y)
        if (mx in 0 until width && my in 0 until height) {
            pixels[my * width + mx] = if (ink != 0) 1 else 0
        }
    }

    fun getPixel(x: Int, y: Int): Int {
        val mx = mapX(x, y)
        val my = mapY(x, y)
        return if (mx in 0 until width && my in 0 until height) {
            pixels[my * width + mx].toInt() and 1
        } else 0
    }

    /** Exact blue-noise-style hash dust matching eink.js drawStochasticDustPixel. */
    fun drawStochasticDustPixel(x: Int, y: Int, density: Float, ink: Int = 1) {
        if (x !in 0 until width || y !in 0 until height || density <= 0f) return
        var n = (x * 374761393) + (y * 668265263)
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        val threshold = (n and 0xFFFF) / 65535.0f
        if (density >= 1.0f || threshold < density) {
            setPixel(x, y, ink)
        }
    }

    fun drawLine(x0f: Float, y0f: Float, x1f: Float, y1f: Float, ink: Int = 1, thickness: Int = 1) {
        var x0 = floor(x0f).toInt()
        var y0 = floor(y0f).toInt()
        val x1 = floor(x1f).toInt()
        val y1 = floor(y1f).toInt()

        val dx = abs(x1 - x0)
        val dy = abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy
        val halfT = thickness / 2

        while (true) {
            if (thickness <= 1) {
                setPixel(x0, y0, ink)
            } else {
                for (ox in -halfT..halfT) {
                    for (oy in -halfT..halfT) {
                        setPixel(x0 + ox, y0 + oy, ink)
                    }
                }
            }
            if (x0 == x1 && y0 == y1) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                x0 += sx
            }
            if (e2 < dx) {
                err += dx
                y0 += sy
            }
        }
    }

    fun drawLine(x0: Int, y0: Int, x1: Int, y1: Int, ink: Int = 1, thickness: Int = 1) =
        drawLine(x0.toFloat(), y0.toFloat(), x1.toFloat(), y1.toFloat(), ink, thickness)

    fun drawCircle(cx: Int, cy: Int, r: Int, ink: Int = 1) {
        if (r < 0) return
        if (r == 0) {
            setPixel(cx, cy, ink)
            return
        }
        var f = 1 - r
        var ddFx = 1
        var ddFy = -2 * r
        var x = 0
        var y = r

        setPixel(cx, cy + r, ink)
        setPixel(cx, cy - r, ink)
        setPixel(cx + r, cy, ink)
        setPixel(cx - r, cy, ink)

        while (x < y) {
            if (f >= 0) {
                y--
                ddFy += 2
                f += ddFy
            }
            x++
            ddFx += 2
            f += ddFx

            setPixel(cx + x, cy + y, ink)
            setPixel(cx - x, cy + y, ink)
            setPixel(cx + x, cy - y, ink)
            setPixel(cx - x, cy - y, ink)
            setPixel(cx + y, cy + x, ink)
            setPixel(cx - y, cy + x, ink)
            setPixel(cx + y, cy - x, ink)
            setPixel(cx - y, cy - x, ink)
        }
    }

    fun fillCircle(cx: Int, cy: Int, r: Int, ink: Int = 1) {
        if (r < 0) return
        if (r == 0) {
            setPixel(cx, cy, ink)
            return
        }
        fun vLine(vx: Int, vy0: Int, len: Int) {
            for (py in vy0 until vy0 + len) setPixel(vx, py, ink)
        }
        vLine(cx, cy - r, 2 * r + 1)

        var f = 1 - r
        var ddFx = 1
        var ddFy = -2 * r
        var x = 0
        var y = r

        while (x < y) {
            if (f >= 0) {
                y--
                ddFy += 2
                f += ddFy
            }
            x++
            ddFx += 2
            f += ddFx

            vLine(cx + x, cy - y, 2 * y + 1)
            vLine(cx - x, cy - y, 2 * y + 1)
            vLine(cx + y, cy - x, 2 * x + 1)
            vLine(cx - y, cy - x, 2 * x + 1)
        }
    }

    fun fillRect(x: Int, y: Int, w: Int, h: Int, ink: Int = 1) {
        if (w <= 0 || h <= 0) return
        for (py in y until y + h) {
            for (px in x until x + w) {
                setPixel(px, py, ink)
            }
        }
    }

    /** Draw a 1-bit MSB-first packed bitmap (Watchy / Adafruit_GFX format). */
    fun drawBitmap(x: Int, y: Int, data: ByteArray, w: Int, h: Int, ink: Int = 1) {
        val bytesPerRow = ceil(w / 8.0).toInt()
        for (j in 0 until h) {
            for (i in 0 until w) {
                val byteIdx = j * bytesPerRow + (i shr 3)
                if (byteIdx >= data.size) continue
                val mask = 0x80 shr (i and 7)
                if ((data[byteIdx].toInt() and mask) != 0) {
                    setPixel(x + i, y + j, ink)
                }
            }
        }
    }

    fun drawText(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        ink: Int = 1,
        align: TextAlignMode = TextAlignMode.LEFT,
        baseline: TextBaselineMode = TextBaselineMode.ALPHABETIC
    ) {
        textRasterizer?.rasterize(this, text, x, y, size, ink, align, baseline)
    }

    /**
     * Render framebuffer to an ARGB_8888 IntArray matching p5/studio/core/eink.js polarity.
     */
    fun toArgbPixels(darkMode: Boolean): IntArray {
        val sub = if (darkMode) 0xFF0D0F12.toInt() else 0xFFEEEEE8.toInt()
        val ink = if (darkMode) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            out[i] = if (pixels[i].toInt() != 0) ink else sub
        }
        return out
    }

    /** Sleep / OLED variant: pure #000000 background and #FFFFFF ink regardless of polarity. */
    fun toOledPixels(dimFactor: Float = 1.0f): IntArray {
        val level = (dimFactor.coerceIn(0.15f, 1.0f) * 255f).roundToInt()
        val ink = (0xFF shl 24) or (level shl 16) or (level shl 8) or level
        val bg = 0xFF000000.toInt()
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            out[i] = if (pixels[i].toInt() != 0) ink else bg
        }
        return out
    }
}
