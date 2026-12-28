package com.ajasra.nowclock

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ajasra.nowclock.data.BalanceAssets
import com.ajasra.nowclock.data.BatteryHelper
import com.ajasra.nowclock.data.UnlockTracker
import com.ajasra.nowclock.eink.AndroidTextRasterizer
import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.toOledAndroidBitmap
import com.ajasra.nowclock.faces.WatchfaceEngine
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fullscreen matte-black OLED Sleep / Always-On / Bedside Clock Mode.
 * Single tap toggles Art <-> Digital. Double tap exits.
 */
class SleepClockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val app = application as NowClockApp
        val lp = window.attributes
        lp.screenBrightness = app.preferences.current().sleepBrightness.coerceIn(0.08f, 1.0f)
        window.attributes = lp

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            SleepClockScreen(onExit = { finish() })
        }
    }
}

@Composable
private fun SleepClockScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as NowClockApp
    var showDigital by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            tick++
        }
    }

    val config = remember(tick) { UnlockTracker.resolveConfig(context, app.preferences) }
    val clockState = remember(tick) { ClockState.now(BatteryHelper.watchyLevel(context)) }
    val rasterizer = remember { AndroidTextRasterizer() }
    val balanceBases = remember { BalanceAssets.load(context) }

    val imageBitmap = remember(config, clockState, showDigital) {
        val buf = EInkBuffer(200, 200, rasterizer)
        WatchfaceEngine.render(buf, config.activeFace, clockState, config, showDigital, balanceBases)
        buf.toOledAndroidBitmap(config.sleepBrightness).asImageBitmap()
    }

    val shiftX = if (config.sleepAntiBurnIn) (sin(tick * 0.7) * 16).roundToInt() else 0
    val shiftY = if (config.sleepAntiBurnIn) (sin(tick * 0.43) * 20).roundToInt() else 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { showDigital = !showDigital },
                    onDoubleTap = { onExit() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.offset { IntOffset(shiftX, shiftY) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .aspectRatio(1f)
            ) {
                drawImage(
                    image = imageBitmap,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.None
                )
            }
            Text(
                text = "TAP: DIGITAL  //  DOUBLE-TAP: EXIT",
                color = Color(0xFF2B2F36),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
