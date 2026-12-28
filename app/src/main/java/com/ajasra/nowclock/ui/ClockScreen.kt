package com.ajasra.nowclock.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajasra.nowclock.data.BalanceAssets
import com.ajasra.nowclock.data.BatteryHelper
import com.ajasra.nowclock.eink.AndroidTextRasterizer
import com.ajasra.nowclock.eink.ClockState
import com.ajasra.nowclock.eink.EInkBuffer
import com.ajasra.nowclock.eink.NowConfig
import com.ajasra.nowclock.eink.toAndroidBitmap
import com.ajasra.nowclock.faces.WatchfaceEngine
import com.ajasra.nowclock.widget.NowClockWidgetProvider
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ClockScreen(
    config: NowConfig,
    onToggleInvert: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSleepMode: () -> Unit
) {
    val context = LocalContext.current
    var showDigital by remember { mutableStateOf(false) }
    var liveTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000L)
            liveTick++
        }
    }

    val clockState = remember(liveTick) {
        ClockState.now(BatteryHelper.watchyLevel(context))
    }

    val darkMode = config.effectiveDarkMode()
    val rasterizer = remember { AndroidTextRasterizer() }
    val balanceBases = remember { BalanceAssets.load(context) }

    val frameBitmap = remember(config, clockState, showDigital, darkMode) {
        val buf = EInkBuffer(200, 200, rasterizer)
        WatchfaceEngine.render(buf, config.activeFace, clockState, config, showDigital, balanceBases)
        buf.toAndroidBitmap(darkMode).asImageBitmap()
    }

    val hh = (if (config.is24h) clockState.hour else clockState.hour12).toString().padStart(2, '0')
    val mm = clockState.minute.toString().padStart(2, '0')

    DotMatrixBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Telemetry Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xEB08090B), RoundedCornerShape(4.dp))
                    .border(1.dp, NowColors.BorderSubtle, RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(NowColors.FgPrimary, CircleShape)
                    )
                    Text(
                        text = "NOW // ${config.activeFace.code} ${config.activeFace.title}",
                        color = NowColors.FgSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                }
                Text(
                    text = "$hh:$mm",
                    color = NowColors.FgPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Bezel-Framed Live 200x200 1-Bit Watchface
            TelemetryPanel(
                title = config.activeFace.title,
                tag = if (showDigital) "DIGITAL" else config.activeFace.subtitle
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF050608), RoundedCornerShape(8.dp))
                        .border(1.dp, NowColors.BorderNode, RoundedCornerShape(8.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        color = NowColors.FgDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    Text(
                        text = "+",
                        color = NowColors.FgDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .border(1.dp, NowColors.BorderSubtle)
                            .clickable { showDigital = !showDigital }
                    ) {
                        drawImage(
                            image = frameBitmap,
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                            filterQuality = FilterQuality.None
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonoButton(
                        label = if (showDigital) "SHOW ART" else "SHOW DIGITAL",
                        modifier = Modifier.weight(1f),
                        onClick = { showDigital = !showDigital }
                    )
                    MonoButton(
                        label = if (darkMode) "PAPER" else "DARK",
                        modifier = Modifier.weight(1f),
                        onClick = onToggleInvert
                    )
                }
            }

            // Functional Clock Actions
            TelemetryPanel(title = "Clock & Widget", tag = "OFFLINE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonoButton(
                        label = "SLEEP CLOCK",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSleepMode
                    )
                    MonoButton(
                        label = "ADD WIDGET",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val mgr = AppWidgetManager.getInstance(context)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(
                                        ComponentName(context, NowClockWidgetProvider::class.java),
                                        null,
                                        null
                                    )
                                }
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                MonoButton(
                    label = "SETTINGS",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenSettings
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
