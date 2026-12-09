package com.minhasdespesas.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minhasdespesas.app.domain.model.CategorySpending
import com.minhasdespesas.app.domain.model.MonthlyComparison
import com.minhasdespesas.app.ui.theme.LocalSemanticColors
import com.minhasdespesas.app.util.formatCurrency
import java.math.BigDecimal

@Composable
fun IncomeVsExpenseBarChart(
    data: List<MonthlyComparison>,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val maxVal = data.maxOfOrNull { maxOf(it.receitas, it.despesas) }
        ?.takeIf { it > BigDecimal.ZERO }
        ?: BigDecimal.ONE

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = semantic.incomeGreen, label = "Receitas")
            LegendDot(color = semantic.dangerRed, label = "Despesas")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            if (data.isEmpty()) return@Canvas
            val groupWidth = size.width / data.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(28f)
            val gap = barWidth * 0.35f
            val chartHeight = size.height - 12f

            data.forEachIndexed { index, item ->
                val centerX = groupWidth * index + groupWidth / 2f
                val recRatio = (item.receitas.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val despRatio = (item.despesas.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)

                val recHeight = (chartHeight * recRatio).coerceAtLeast(if (item.receitas > BigDecimal.ZERO) 6f else 0f)
                val despHeight = (chartHeight * despRatio).coerceAtLeast(if (item.despesas > BigDecimal.ZERO) 6f else 0f)

                drawRoundRect(
                    color = semantic.incomeGreen,
                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - recHeight),
                    size = Size(barWidth, recHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = semantic.dangerRed,
                    topLeft = Offset(centerX + gap / 2f, size.height - despHeight),
                    size = Size(barWidth, despHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { item ->
                Text(
                    text = item.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategorySpending>,
    total: BigDecimal,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(170.dp)) {
                val strokeWidth = 34f
                if (items.isEmpty() || total <= BigDecimal.ZERO) {
                    drawArc(
                        color = Color.Gray.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth)
                    )
                    return@Canvas
                }

                var startAngle = -90f
                items.forEach { entry ->
                    val sweep = (entry.percentage * 360f).coerceAtLeast(2f)
                    drawArc(
                        color = Color(entry.category.colorHex),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatCurrency(total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(Color(entry.category.colorHex), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = entry.category.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${formatCurrency(entry.total)} (${String.format("%.1f", entry.percentage * 100)}%)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
