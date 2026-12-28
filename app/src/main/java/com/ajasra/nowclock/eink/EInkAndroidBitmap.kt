package com.ajasra.nowclock.eink

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Android Canvas-backed 1-bit text rasterizer matching eink.js drawText thresholding (alpha > 128).
 */
class AndroidTextRasterizer : TextRasterizer {
    private val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.MONOSPACE
    }
    private val rowPixels = IntArray(200)

    override fun rasterize(
        buffer: EInkBuffer,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        ink: Int,
        align: TextAlignMode,
        baseline: TextBaselineMode
    ) {
        if (text.isEmpty()) return
        bitmap.eraseColor(Color.TRANSPARENT)
        paint.textSize = size
        paint.textAlign = when (align) {
            TextAlignMode.LEFT -> Paint.Align.LEFT
            TextAlignMode.CENTER -> Paint.Align.CENTER
            TextAlignMode.RIGHT -> Paint.Align.RIGHT
        }

        val fm = paint.fontMetrics
        val drawY = when (baseline) {
            TextBaselineMode.TOP -> y - fm.ascent
            TextBaselineMode.MIDDLE -> y - (fm.ascent + fm.descent) * 0.5f
            TextBaselineMode.ALPHABETIC -> y
        }

        canvas.drawText(text, x, drawY, paint)

        val yStart = maxOf(0, floor(drawY + fm.ascent - 2f).toInt())
        val yEnd = minOf(buffer.height, ceil(drawY + fm.descent + 2f).toInt())
        if (yEnd <= yStart) return

        for (py in yStart until yEnd) {
            bitmap.getPixels(rowPixels, 0, buffer.width, 0, py, buffer.width, 1)
            for (px in 0 until buffer.width) {
                val alpha = (rowPixels[px] ushr 24) and 0xFF
                if (alpha > 128) {
                    buffer.setPixel(px, py, ink)
                }
            }
        }
    }
}

fun EInkBuffer.toAndroidBitmap(darkMode: Boolean): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bmp.setPixels(toArgbPixels(darkMode), 0, width, 0, 0, width, height)
    return bmp
}

fun EInkBuffer.toOledAndroidBitmap(dimFactor: Float = 1.0f): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bmp.setPixels(toOledPixels(dimFactor), 0, width, 0, 0, width, height)
    return bmp
}
