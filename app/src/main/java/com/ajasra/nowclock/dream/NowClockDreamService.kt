package com.ajasra.nowclock.dream

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import com.ajasra.nowclock.NowClockApp
import com.ajasra.nowclock.data.BatteryHelper
import com.ajasra.nowclock.data.UnlockTracker
import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.faces.VectorWatchfaceRenderer
import kotlin.math.sin

/**
 * Android Screen Saver (Daydream) displaying the active NOW watchface on a true #000000 OLED canvas
 * with subtle anti-burn-in pixel shift when docked/charging.
 */
class NowClockDreamService : DreamService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var imageView: ImageView
    private var showDigital = false
    private var shiftStep = 0

    private val tickRunnable = object : Runnable {
        override fun run() {
            renderNow()
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = false

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener {
                showDigital = !showDigital
                renderNow()
            }
        }
        val sizePx = (minOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels) * 0.78f).toInt()
        root.addView(imageView, FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER))
        setContentView(root)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        handler.post(tickRunnable)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(tickRunnable)
        super.onDreamingStopped()
    }

    private fun renderNow() {
        val app = application as NowClockApp
        val config = UnlockTracker.resolveConfig(this, app.preferences)
        val clockState = ClockState.now(BatteryHelper.watchyLevel(this))

        val sizePx = (minOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels) * 0.78f).toInt()
        imageView.setImageBitmap(
            VectorWatchfaceRenderer.renderToBitmap(
                sizePx = sizePx,
                face = config.activeFace,
                state = clockState,
                config = config,
                showDigital = showDigital,
                darkMode = true,
                oledMode = true,
                dimFactor = config.sleepBrightness
            )
        )

        if (config.sleepAntiBurnIn) {
            shiftStep++
            val dx = (sin(shiftStep * 0.7) * 14f).toFloat()
            val dy = (sin(shiftStep * 0.41) * 18f).toFloat()
            imageView.translationX = dx
            imageView.translationY = dy
        } else {
            imageView.translationX = 0f
            imageView.translationY = 0f
        }
    }
}
