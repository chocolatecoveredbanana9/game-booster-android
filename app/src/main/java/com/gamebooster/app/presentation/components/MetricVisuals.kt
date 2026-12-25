package com.gamebooster.app.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.SecondaryGreen
import com.gamebooster.app.presentation.theme.SecondaryText

@Composable
fun MetricGauge(
    progress: Float?,
    label: String,
    valueText: String,
    subText: String? = null,
    accentColor: Color = NeonGreen,
    size: Dp = 92.dp
) {
    val animated by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "gauge_progress"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Canvas(modifier = Modifier.size(size)) {
                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2f
                val arcSize = Size(this.size.width - stroke.width, this.size.height - stroke.width)
                drawArc(
                    color = Color(0xFF1D2B1D),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = stroke
                )
                if (progress != null) {
                    drawArc(
                        brush = Brush.sweepGradient(listOf(SecondaryGreen, accentColor, SecondaryGreen)),
                        startAngle = 135f,
                        sweepAngle = 270f * animated,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = stroke
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    color = if (progress != null) PureWhite else SecondaryText,
                    fontSize = if (valueText.length > 6) 11.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        color = SecondaryText,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(color = accentColor, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun TelemetryLineChart(
    title: String,
    values: List<Float>,
    unit: String,
    accentColor: Color = NeonGreen,
    minRange: Float = 0f,
    maxRange: Float? = null,
    modifier: Modifier = Modifier,
    height: Dp = 88.dp
) {
    GamingCard(modifier = modifier, accentColor = accentColor, contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold)
            )
            Text(
                text = values.lastOrNull()?.let { String.format(java.util.Locale.US, "%.1f %s", it, unit) } ?: "Waiting...",
                style = MaterialTheme.typography.labelLarge.copy(color = accentColor, fontSize = 12.sp)
            )
        }
        Spacer(Modifier.height(8.dp))
        if (values.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (values.isEmpty()) "No live samples available" else "Collecting graph history...",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            val computedMax = maxRange ?: (values.maxOrNull() ?: 100f).coerceAtLeast(minRange + 10f)
            val span = (computedMax - minRange).coerceAtLeast(1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
            ) {
                val w = this.size.width
                val h = this.size.height

                // Horizontal subtle grid lines
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(
                        color = Color(0xFF1D2A1D),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                val stepX = w / (values.size - 1).coerceAtLeast(1)
                val linePath = Path()
                val fillPath = Path()

                values.forEachIndexed { idx, value ->
                    val norm = ((value - minRange) / span).coerceIn(0f, 1f)
                    val x = idx * stepX
                    val y = h - (norm * (h - 8f)) - 4f
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo((values.size - 1) * stepX, h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.02f))
                    )
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                val lastY = h - (((values.last() - minRange) / span).coerceIn(0f, 1f) * (h - 8f)) - 4f
                drawCircle(
                    color = accentColor,
                    radius = 4.dp.toPx(),
                    center = Offset((values.size - 1) * stepX, lastY)
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text.uppercase(),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
