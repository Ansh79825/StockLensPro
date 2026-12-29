package com.stocklens.pro.core.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.model.HeatmapPeriod
import com.stocklens.pro.core.model.StockSummary
import kotlin.math.abs

private val ChartPalette = listOf(
    Color(0xFF10B981),
    Color(0xFF38BDF8),
    Color(0xFFF59E0B),
    Color(0xFFA855F7),
    Color(0xFFFB7185),
    Color(0xFF2DD4BF),
    Color(0xFF818CF8)
)

@Composable
fun MarketTreemapHeatmap(
    stocks: List<StockSummary>,
    period: HeatmapPeriod,
    onStockClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val sorted = stocks.sortedByDescending { it.fundamentals.marketCapCr }.take(24)
    if (sorted.isEmpty()) return

    fun metricOf(s: StockSummary): Double = when (period) {
        HeatmapPeriod.DAY -> s.changePercent
        HeatmapPeriod.WEEK -> s.weekChangePercent
        HeatmapPeriod.MONTH -> s.monthChangePercent
        HeatmapPeriod.VOLUME -> (s.technicals.relativeVolume - 1.0) * 10.0
    }

    fun tileColor(valPct: Double): Color {
        val intensity = (abs(valPct) / 4.0).coerceIn(0.18, 0.92).toFloat()
        return if (valPct >= 0) {
            Color(0xFF0E6F4E).copy(alpha = 0.5f + intensity * 0.5f)
        } else {
            Color(0xFF991B1B).copy(alpha = 0.5f + intensity * 0.5f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(c.background)
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        sorted.chunked(4).forEachIndexed { rowIdx, rowItems ->
            val rowWeightSum = rowItems.sumOf { it.fundamentals.marketCapCr }.coerceAtLeast(1.0)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (rowIdx < 2) 76.dp else 58.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                rowItems.forEach { s ->
                    val mv = metricOf(s)
                    val w = ((s.fundamentals.marketCapCr / rowWeightSum).toFloat()).coerceIn(0.14f, 0.55f)
                    Box(
                        modifier = Modifier
                            .weight(w)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(tileColor(mv))
                            .clickable { onStockClick(s.symbol) }
                            .padding(5.dp)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = s.symbol,
                                color = Color.White,
                                fontSize = if (rowIdx < 2) 11.sp else 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (period == HeatmapPeriod.VOLUME) "${Formatters.formatNumber(s.technicals.relativeVolume, 1)}x"
                                else Formatters.formatPercent(mv),
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 9.sp,
                                style = TabularNumberStyle,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllocationDonutChart(
    items: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val topItems = items.take(6)
    val total = topItems.sumOf { it.second }.coerceAtLeast(0.01)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = -90f
                val stroke = 20.dp.toPx()
                topItems.forEachIndexed { idx, (_, pct) ->
                    val sweep = ((pct / total) * 360.0).toFloat()
                    drawArc(
                        color = ChartPalette[idx % ChartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${topItems.size}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text("Segments", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            topItems.forEachIndexed { idx, (label, pct) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ChartPalette[idx % ChartPalette.size])
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(Formatters.formatPercent(pct, false), style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun DualLineChart(
    primarySeries: List<Double>,
    secondarySeries: List<Double> = emptyList(),
    primaryLabel: String = "Strategy",
    secondaryLabel: String = "Benchmark",
    primaryColor: Color? = null,
    secondaryColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val pColor = primaryColor ?: c.primary
    val sColor = secondaryColor ?: c.textMuted
    if (primarySeries.size < 2) return
    val all = primarySeries + secondarySeries
    val minV = all.minOrNull() ?: 0.0
    val maxV = all.maxOrNull() ?: 1.0
    val range = (maxV - minV).coerceAtLeast(0.01)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(pColor))
                Spacer(Modifier.width(4.dp))
                Text(primaryLabel, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
            if (secondarySeries.size >= 2) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(sColor))
                    Spacer(Modifier.width(4.dp))
                    Text(secondaryLabel, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            fun drawCurve(data: List<Double>, col: Color, width: Float) {
                if (data.size < 2) return
                val path = Path()
                val step = size.width / (data.size - 1).coerceAtLeast(1)
                data.forEachIndexed { i, v ->
                    val x = i * step
                    val y = size.height * (1f - ((v - minV) / range).toFloat())
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, col, style = Stroke(width = width))
            }
            drawCurve(secondarySeries, sColor, 2f)
            drawCurve(primarySeries, pColor, 2.8f)
        }
    }
}

@Composable
fun NormalizedComparisonChart(
    seriesMap: Map<String, List<Double>>,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    if (seriesMap.isEmpty()) return
    val normalized = seriesMap.mapValues { (_, vals) ->
        val base = vals.firstOrNull()?.takeIf { it > 0 } ?: 1.0
        vals.map { it / base * 100.0 }
    }
    val all = normalized.values.flatten()
    val minV = all.minOrNull() ?: 95.0
    val maxV = all.maxOrNull() ?: 105.0
    val range = (maxV - minV).coerceAtLeast(0.5)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            normalized.keys.forEachIndexed { idx, sym ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(ChartPalette[idx % ChartPalette.size]))
                    Spacer(Modifier.width(4.dp))
                    Text(sym, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            normalized.entries.forEachIndexed { idx, (_, vals) ->
                if (vals.size < 2) return@forEachIndexed
                val path = Path()
                val step = size.width / (vals.size - 1)
                vals.forEachIndexed { i, v ->
                    val x = i * step
                    val y = size.height * (1f - ((v - minV) / range).toFloat())
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, ChartPalette[idx % ChartPalette.size], style = Stroke(width = 2.4f))
            }
        }
    }
}
