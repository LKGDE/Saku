package com.saku.finance.ui.components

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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saku.finance.domain.util.CategoryBreakdown
import com.saku.finance.domain.util.FinanceCalculator
import com.saku.finance.domain.util.MonthlyTrendPoint
import com.saku.finance.ui.theme.LocalSakuColors

@Composable
fun CategoryDonutChart(
    breakdown: List<CategoryBreakdown>,
    centerLabel: String,
    centerTotal: Long,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current

    Box(
        modifier = modifier.size(190.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(176.dp)) {
            val strokeWidth = 24.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            if (breakdown.isEmpty()) {
                drawArc(
                    color = sakuColors.subtleSurface,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            } else {
                var startAngle = -90f
                val gapDegrees = if (breakdown.size > 1) 3.5f else 0f
                breakdown.forEach { item ->
                    val sweep = (item.percentage * 360f) - gapDegrees
                    if (sweep > 0.5f) {
                        drawArc(
                            color = Color(item.category.colorHex),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                    startAngle += item.percentage * 360f
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = sakuColors.mutedText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = FinanceCalculator.formatCompactCurrency(centerTotal),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun SixMonthTrendChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val maxVal = points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = sakuColors.income, label = "Pemasukan")
            LegendDot(color = sakuColors.expense, label = "Pengeluaran")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.24f).coerceIn(8.dp.toPx(), 18.dp.toPx())
            val barGap = 4.dp.toPx()
            val chartHeight = size.height - 6.dp.toPx()

            // Subtle baseline
            drawLine(
                color = sakuColors.cardBorder,
                start = Offset(0f, chartHeight),
                end = Offset(size.width, chartHeight),
                strokeWidth = 1.dp.toPx()
            )

            points.forEachIndexed { index, point ->
                val centerX = groupWidth * index + groupWidth / 2f
                val incomeHeight = (point.income.toFloat() / maxVal.toFloat()) * (chartHeight * 0.92f)
                val expenseHeight = (point.expense.toFloat() / maxVal.toFloat()) * (chartHeight * 0.92f)

                val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                if (point.income > 0L) {
                    val h = incomeHeight.coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = sakuColors.income,
                        topLeft = Offset(centerX - barWidth - barGap / 2f, chartHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                }

                if (point.expense > 0L) {
                    val h = expenseHeight.coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = sakuColors.expense,
                        topLeft = Offset(centerX + barGap / 2f, chartHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = sakuColors.mutedText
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
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalSakuColors.current.mutedText
        )
    }
}
