package com.keyline.morse.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.keyline.morse.ui.theme.Keyline
import com.keyline.morse.ui.theme.MorseMono

/**
 * Glowing amber CW signal lamp synced with active audio / keying state.
 */
@Composable
fun SignalLamp(
    isActive: Boolean,
    flashEnabled: Boolean = true,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val colors = Keyline.colors
    val glow by animateFloatAsState(
        targetValue = if (isActive && flashEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = if (isActive) 25 else 90),
        label = "lampGlow"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer radial halo
            if (glow > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.lampGlow.copy(alpha = 0.52f * glow),
                            colors.lampGlow.copy(alpha = 0.14f * glow),
                            Color.Transparent
                        ),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
            }

            // Outer brass bezel ring
            drawCircle(
                color = if (glow > 0.15f) colors.accent.copy(alpha = 0.65f + 0.35f * glow) else colors.surfaceBorder,
                radius = r * 0.66f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Lamp core
            val coreColor = if (glow > 0.05f) {
                colors.lampOff.copy(
                    red = colors.lampOff.red + (colors.lampGlow.red - colors.lampOff.red) * glow,
                    green = colors.lampOff.green + (colors.lampGlow.green - colors.lampOff.green) * glow,
                    blue = colors.lampOff.blue + (colors.lampGlow.blue - colors.lampOff.blue) * glow
                )
            } else {
                colors.lampOff
            }

            drawCircle(
                color = coreColor,
                radius = r * 0.54f,
                center = center
            )

            if (glow > 0.1f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f * glow),
                    radius = r * 0.22f,
                    center = Offset(center.x - r * 0.1f, center.y - r * 0.1f)
                )
            }
        }
    }
}

/**
 * Geometric Morse dot/dash pill renderer.
 */
@Composable
fun MorseGlyphRow(
    pattern: String,
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp,
    dashWidth: Dp = 24.dp,
    spacing: Dp = 5.dp,
    color: Color = Keyline.colors.accent
) {
    val clean = pattern.replace('·', '.').replace('—', '-')
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        clean.forEach { ch ->
            when (ch) {
                '.' -> Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
                '-' -> Box(
                    modifier = Modifier
                        .size(width = dashWidth, height = dotSize)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
                ' ' -> Box(modifier = Modifier.size(width = spacing * 1.6f, height = 1.dp))
                '/' -> Box(
                    modifier = Modifier
                        .size(width = 2.dp, height = dotSize * 1.5f)
                        .clip(RoundedCornerShape(50))
                        .background(color.copy(alpha = 0.4f))
                )
            }
        }
    }
}

/**
 * Live scrolling CW oscilloscope tape showing recent key-down pulses.
 */
@Composable
fun SignalTapeStrip(
    samples: List<Float>,
    modifier: Modifier = Modifier,
    activeColor: Color = Keyline.colors.accent
) {
    val colors = Keyline.colors
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bg.copy(alpha = 0.7f))
            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(12.dp))
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Subtle baseline & guide grid
        drawLine(
            color = colors.surfaceBorder.copy(alpha = 0.6f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx()
        )
        val count = samples.size.coerceAtLeast(1)
        val step = w / count.toFloat()
        val barW = (step * 0.78f).coerceAtLeast(2f)

        samples.forEachIndexed { idx, value ->
            if (value > 0.05f) {
                val x = idx * step
                val barH = (h * 0.56f * value.coerceIn(0f, 1f)).coerceAtLeast(6f)
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(x, midY - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun AccuracyRing(
    progress: Float,
    label: String,
    size: Dp = 68.dp,
    accentColor: Color = Keyline.colors.accent,
    modifier: Modifier = Modifier
) {
    val colors = Keyline.colors
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(450),
        label = "accRing"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = colors.surfaceBorder,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animated > 0.005f) {
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = MorseMono,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary
        )
    }
}

@Composable
fun <T> FilterPillRow(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Keyline.colors
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) colors.accent else colors.surface)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) colors.accent else colors.surfaceBorder,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.onAccent else colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun StatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Keyline.colors.textPrimary
) {
    val colors = Keyline.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceRaised)
            .border(1.dp, colors.surfaceBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MorseMono),
                color = valueColor
            )
        }
    }
}
