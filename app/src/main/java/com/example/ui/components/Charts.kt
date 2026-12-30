package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SmashingBlue
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingOrange
import com.example.ui.theme.SmashingRed
import kotlin.math.max

data class MonthlyBarPoint(
    val label: String,
    val revenue: Double,
    val expenses: Double
)

@Composable
fun RevenueVsExpenseBarChart(
    points: List<MonthlyBarPoint>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val maxVal = max(1000.0, points.maxOfOrNull { max(it.revenue, it.expenses) } ?: 1000.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = SmashingGreen, label = "Revenue")
            LegendDot(color = SmashingRed, label = "Expenses")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
        ) {
            val h = size.height
            val w = size.width
            for (step in 0..3) {
                val y = h * (step / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.isEmpty()) return@Canvas
            val groupWidth = w / points.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(34.dp.toPx())
            val gap = 6.dp.toPx()

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val revH = ((pt.revenue / maxVal).toFloat() * (h - 8.dp.toPx())).coerceAtLeast(4.dp.toPx())
                val expH = ((pt.expenses / maxVal).toFloat() * (h - 8.dp.toPx())).coerceAtLeast(4.dp.toPx())

                drawRoundRect(
                    color = SmashingGreen,
                    topLeft = Offset(centerX - barWidth - gap / 2f, h - revH),
                    size = Size(barWidth, revH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = SmashingRed,
                    topLeft = Offset(centerX + gap / 2f, h - expH),
                    size = Size(barWidth, expH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val net = pt.revenue - pt.expenses
                    Text(
                        text = formatInr(net),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (net >= 0) SmashingGreen else SmashingRed
                    )
                }
            }
        }
    }
}

@Composable
fun OwnerSpendSplitBar(
    jatinTotal: Double,
    aakashTotal: Double,
    modifier: Modifier = Modifier
) {
    val total = (jatinTotal + aakashTotal).coerceAtLeast(1.0)
    val jatinRatio = (jatinTotal / total).toFloat().coerceIn(0.05f, 0.95f)
    val aakashRatio = 1f - jatinRatio

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(99.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(jatinRatio)
                    .height(14.dp)
                    .background(SmashingBlue)
            )
            Box(
                modifier = Modifier
                    .weight(aakashRatio)
                    .height(14.dp)
                    .background(SmashingOrange)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                LegendDot(color = SmashingBlue, label = "Jatin")
                Text(
                    text = "${formatInr(jatinTotal)} (${(jatinRatio * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                LegendDot(color = SmashingOrange, label = "Aakash")
                Text(
                    text = "${formatInr(aakashTotal)} (${(aakashRatio * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
