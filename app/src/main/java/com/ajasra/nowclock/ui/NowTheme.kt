package com.ajasra.nowclock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Exact monochrome palette from F:\01_PROJECTS\331_NOW\p5\studio\styles.css */
object NowColors {
    val Void = Color(0xFF000000)
    val Matte = Color(0xFF08090B)
    val Panel = Color(0xD90E1014)
    val Node = Color(0xFF0D0F12)
    val NodeActive = Color(0xFF13171F)

    val FgPrimary = Color(0xFFFFFFFF)
    val FgSecondary = Color(0xFFE4E7EC)
    val FgMuted = Color(0xFF8A909E)
    val FgDim = Color(0xFF717684)

    val BorderSubtle = Color(0x26FFFFFF)
    val BorderNode = Color(0x40FFFFFF)
    val BorderBracket = Color(0x66FFFFFF)
    val BorderActive = Color(0xFFFFFFFF)
}

@Composable
fun DotMatrixBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NowColors.Matte)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 24.dp.toPx()
            val dotColor = Color(0x14FFFFFF)
            var y = step * 0.5f
            while (y < size.height) {
                var x = step * 0.5f
                while (x < size.width) {
                    drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        content()
    }
}

/** Framed telemetry panel with L-shaped corner brackets matching `.panel::before/::after`. */
@Composable
fun TelemetryPanel(
    title: String,
    tag: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NowColors.Panel, shape)
            .border(1.dp, NowColors.BorderSubtle, shape)
            .drawBehind {
                val len = 10.dp.toPx()
                val stroke = 2.dp.toPx()
                val c = NowColors.BorderBracket
                // Top-left L bracket
                drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
                drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
                // Bottom-right L bracket
                drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
                drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
            }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                color = NowColors.FgPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                maxLines = 1
            )
            if (tag != null) {
                Text(
                    text = tag.uppercase(),
                    color = NowColors.FgMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(NowColors.BorderSubtle)
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
fun MonoButton(
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(3.dp)
    val bg = if (active) NowColors.NodeActive else NowColors.Node
    val border = if (active) NowColors.BorderActive else NowColors.BorderNode
    val fg = if (active) NowColors.FgPrimary else NowColors.FgSecondary

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(if (active) 1.5.dp else 1.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            color = fg,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 1.0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MonoToggleRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val shape = RoundedCornerShape(3.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NowColors.Node, shape)
            .border(1.dp, NowColors.BorderSubtle, shape)
            .clickable { onToggle(!checked) }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            color = NowColors.FgSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 16.dp)
                .background(NowColors.Void, RoundedCornerShape(2.dp))
                .border(1.dp, if (checked) NowColors.FgPrimary else NowColors.BorderNode, RoundedCornerShape(2.dp))
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(if (checked) NowColors.FgPrimary else NowColors.FgDim)
            )
        }
    }
}

@Composable
fun MonoSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label.uppercase(),
                color = NowColors.FgMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp
            )
            Text(
                text = valueText,
                color = NowColors.FgPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = NowColors.FgPrimary,
                activeTrackColor = NowColors.FgPrimary,
                inactiveTrackColor = Color(0x26FFFFFF)
            )
        )
    }
}
