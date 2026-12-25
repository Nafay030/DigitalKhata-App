package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KhataRedBright
import com.example.ui.theme.khataColors

data class ChartSlice(
    val label: String,
    val value: Double,
    val color: Color
)

data class DualBarPoint(
    val label: String,
    val firstValue: Double,
    val secondValue: Double
)

@Composable
fun DonutBreakdownChart(
    slices: List<ChartSlice>,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    strokeWidth: Dp = 16.dp
) {
    val trackColor = MaterialTheme.khataColors.chipBg
    val validSlices = slices.filter { it.value > 0.0 }
    val total = validSlices.sumOf { it.value }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val diameter = minOf(this.size.width, this.size.height) - strokePx
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (total > 0.0) {
                var startAngle = -90f
                val gapDeg = if (validSlices.size > 1) 3f else 0f
                validSlices.forEach { slice ->
                    val rawSweep = ((slice.value / total) * 360f).toFloat()
                    val sweep = (rawSweep - gapDeg).coerceAtLeast(1.5f)
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.khataColors.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DualBarTrendChart(
    points: List<DualBarPoint>,
    firstColor: Color,
    secondColor: Color,
    firstLabel: String,
    secondLabel: String,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.khataColors.divider
    val maxVal = points.maxOfOrNull { maxOf(it.firstValue, it.secondValue) }?.takeIf { it > 0.0 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
        ) {
            val h = size.height
            val w = size.width
            val bottomPad = 6.dp.toPx()
            val topPad = 8.dp.toPx()
            val chartH = (h - bottomPad - topPad).coerceAtLeast(1f)

            // Subtle horizontal reference lines
            for (i in 0..2) {
                val y = topPad + chartH * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.isNotEmpty()) {
                val groupW = w / points.size
                val barW = (groupW * 0.28f).coerceIn(6.dp.toPx(), 16.dp.toPx())
                val innerGap = 3.dp.toPx()

                points.forEachIndexed { idx, pt ->
                    val centerX = idx * groupW + groupW / 2f
                    val firstH = ((pt.firstValue / maxVal) * chartH).toFloat().coerceAtLeast(if (pt.firstValue > 0) 4.dp.toPx() else 0f)
                    val secondH = ((pt.secondValue / maxVal) * chartH).toFloat().coerceAtLeast(if (pt.secondValue > 0) 4.dp.toPx() else 0f)
                    val baseLine = h - bottomPad

                    if (firstH > 0f) {
                        drawRoundRect(
                            color = firstColor,
                            topLeft = Offset(centerX - barW - innerGap / 2f, baseLine - firstH),
                            size = Size(barW, firstH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    if (secondH > 0f) {
                        drawRoundRect(
                            color = secondColor,
                            topLeft = Offset(centerX + innerGap / 2f, baseLine - secondH),
                            size = Size(barW, secondH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.khataColors.textMuted,
                        fontSize = 10.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(firstColor, firstLabel)
            ChartLegendItem(secondColor, secondLabel)
        }
    }
}

@Composable
fun ChartLegendItem(color: Color, label: String, trailingText: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.khataColors.textSecondary,
            maxLines = 1
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StackedSplitBar(
    segments: List<ChartSlice>,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val trackColor = MaterialTheme.khataColors.chipBg
    val valid = segments.filter { it.value > 0.0 }
    val total = valid.sumOf { it.value }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor),
        horizontalArrangement = Arrangement.spacedBy(if (valid.size > 1) 2.dp else 0.dp)
    ) {
        if (total > 0.0) {
            valid.forEach { seg ->
                val weight = (seg.value / total).toFloat().coerceAtLeast(0.02f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .fillMaxHeight()
                        .background(seg.color)
                )
            }
        }
    }
}

@Composable
fun CategoryProgressRow(
    label: String,
    amountText: String,
    percent: Int,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$amountText ($percent%)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.khataColors.textSecondary,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.khataColors.chipBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun DashboardPdfButton(
    onClick: () -> Unit,
    testTag: String,
    label: String = "PDF"
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = KhataRedBright.copy(alpha = 0.12f),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = "Download $label",
                tint = KhataRedBright,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KhataRedBright,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun DashboardMiniMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.khataColors.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                color = accent,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
