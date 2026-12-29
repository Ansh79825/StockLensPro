package com.stocklens.pro.core.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.TechnicalIndicatorEngine
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.model.ChartDrawing
import com.stocklens.pro.core.model.ChartType
import com.stocklens.pro.core.model.DrawingToolType
import com.stocklens.pro.core.model.IndicatorType
import com.stocklens.pro.core.model.OHLCVBar
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InteractiveFinancialChart(
    symbol: String,
    rawBars: List<OHLCVBar>,
    chartType: ChartType,
    enabledIndicators: Set<IndicatorType>,
    drawingTool: DrawingToolType,
    drawings: List<ChartDrawing>,
    onAddDrawing: (ChartDrawing) -> Unit,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 260.dp
) {
    val c = StockLensUi.colors
    if (rawBars.isEmpty()) return

    val bars = remember(rawBars, chartType) {
        if (chartType == ChartType.HEIKIN_ASHI) TechnicalIndicatorEngine.heikinAshi(rawBars) else rawBars
    }
    val closes = remember(bars) { bars.map { it.close } }
    val sma20 = remember(closes, enabledIndicators) {
        if (IndicatorType.SMA_20 in enabledIndicators) TechnicalIndicatorEngine.smaSeries(closes, 20) else emptyList()
    }
    val sma50 = remember(closes, enabledIndicators) {
        if (IndicatorType.SMA_50 in enabledIndicators) TechnicalIndicatorEngine.smaSeries(closes, 50) else emptyList()
    }
    val sma200 = remember(closes, enabledIndicators) {
        if (IndicatorType.SMA_200 in enabledIndicators) TechnicalIndicatorEngine.smaSeries(closes, 200) else emptyList()
    }
    val ema20 = remember(closes, enabledIndicators) {
        if (IndicatorType.EMA_20 in enabledIndicators) TechnicalIndicatorEngine.emaSeries(closes, 20) else emptyList()
    }
    val bb = remember(closes, enabledIndicators) {
        if (IndicatorType.BOLLINGER in enabledIndicators) TechnicalIndicatorEngine.bollingerSeries(closes) else null
    }
    val vwap = remember(bars, enabledIndicators) {
        if (IndicatorType.VWAP in enabledIndicators) TechnicalIndicatorEngine.vwapSeries(bars) else emptyList()
    }
    val rsiSeries = remember(closes, enabledIndicators) {
        if (IndicatorType.RSI in enabledIndicators) TechnicalIndicatorEngine.rsiSeries(closes, 14) else emptyList()
    }
    val macdSeries = remember(closes, enabledIndicators) {
        if (IndicatorType.MACD in enabledIndicators) TechnicalIndicatorEngine.macdSeries(closes) else null
    }

    var visibleCount by remember(bars.size) { mutableIntStateOf(min(70, bars.size).coerceAtLeast(15)) }
    var endOffset by remember(bars.size) { mutableIntStateOf(0) } // 0 = latest bar
    var selectedIdx by remember { mutableStateOf<Int?>(null) }
    var pendingStart by remember { mutableStateOf<Pair<Int, Double>?>(null) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val endIdx = (bars.size - endOffset).coerceIn(1, bars.size)
    val startIdx = (endIdx - visibleCount).coerceAtLeast(0)
    val visibleBars = bars.subList(startIdx, endIdx)

    val minPrice = visibleBars.minOf { it.low } * 0.992
    val maxPrice = visibleBars.maxOf { it.high } * 1.008
    val priceRange = (maxPrice - minPrice).coerceAtLeast(0.01)

    val inspectedBar = selectedIdx?.let { bars.getOrNull(it) } ?: bars.last()

    Column(modifier = modifier.fillMaxWidth()) {
        // Live OHLCV Inspection HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceElevated)
                .border(1.dp, c.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = inspectedBar.dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = c.textMuted,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("O ${Formatters.formatNumber(inspectedBar.open, 1)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textSecondary)
                Text("H ${Formatters.formatNumber(inspectedBar.high, 1)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.positive)
                Text("L ${Formatters.formatNumber(inspectedBar.low, 1)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.negative)
                Text("C ${Formatters.formatNumber(inspectedBar.close, 1)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textPrimary, fontWeight = FontWeight.Bold)
            }
        }

        if (drawingTool != DrawingToolType.NONE) {
            Text(
                text = if (pendingStart == null) "Drawing: ${drawingTool.label} — tap chart to place" else "Tap second point to finish ${drawingTool.label}",
                style = MaterialTheme.typography.labelSmall,
                color = c.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        // Main Price Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(10.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
                    .padding(end = 50.dp, top = 8.dp, bottom = 18.dp, start = 6.dp)
                    .pointerInput(bars.size, visibleCount, endOffset, drawingTool) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (drawingTool == DrawingToolType.NONE) {
                                if (zoom != 1f) {
                                    visibleCount = (visibleCount / zoom).roundToInt().coerceIn(20, bars.size)
                                }
                                dragAccum += pan.x
                                if (kotlin.math.abs(dragAccum) > 12f) {
                                    val shift = (dragAccum / 12f).roundToInt()
                                    endOffset = (endOffset + shift).coerceIn(0, (bars.size - visibleCount).coerceAtLeast(0))
                                    dragAccum = 0f
                                }
                            }
                        }
                    }
                    .pointerInput(bars.size, startIdx, endIdx, drawingTool, minPrice, maxPrice) {
                        detectTapGestures { offset ->
                            val count = (endIdx - startIdx).coerceAtLeast(1)
                            val relIdx = ((offset.x / size.width.coerceAtLeast(1)) * count).toInt().coerceIn(0, count - 1)
                            val globalIdx = startIdx + relIdx
                            val tappedPrice = maxPrice - (offset.y / size.height.coerceAtLeast(1)) * priceRange
                            if (drawingTool == DrawingToolType.NONE) {
                                selectedIdx = if (selectedIdx == globalIdx) null else globalIdx
                            } else if (drawingTool == DrawingToolType.HORIZONTAL_LINE || drawingTool == DrawingToolType.VERTICAL_LINE) {
                                onAddDrawing(
                                    ChartDrawing(
                                        id = UUID.randomUUID().toString(),
                                        symbol = symbol,
                                        type = drawingTool,
                                        startIndex = globalIdx,
                                        startPrice = tappedPrice,
                                        endIndex = globalIdx,
                                        endPrice = tappedPrice,
                                        label = "${drawingTool.label} ${Formatters.formatNumber(tappedPrice, 1)}"
                                    )
                                )
                            } else {
                                val first = pendingStart
                                if (first == null) {
                                    pendingStart = globalIdx to tappedPrice
                                } else {
                                    onAddDrawing(
                                        ChartDrawing(
                                            id = UUID.randomUUID().toString(),
                                            symbol = symbol,
                                            type = drawingTool,
                                            startIndex = first.first,
                                            startPrice = first.second,
                                            endIndex = globalIdx,
                                            endPrice = tappedPrice,
                                            label = drawingTool.label
                                        )
                                    )
                                    pendingStart = null
                                }
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val count = visibleBars.size.coerceAtLeast(1)
                val slotW = w / count
                fun xOf(localIdx: Int) = (localIdx + 0.5f) * slotW
                fun yOf(price: Double) = ((maxPrice - price) / priceRange * h).toFloat()

                // Horizontal grid lines
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                for (g in 0..4) {
                    val gy = h * g / 4f
                    drawLine(c.border.copy(alpha = 0.55f), Offset(0f, gy), Offset(w, gy), 1f, pathEffect = dash)
                }

                // Price series
                when (chartType) {
                    ChartType.LINE, ChartType.AREA -> {
                        val linePath = Path()
                        val fillPath = Path()
                        val lineColor = if (visibleBars.last().close >= visibleBars.first().open) c.positive else c.negative
                        visibleBars.forEachIndexed { i, bar ->
                            val x = xOf(i)
                            val y = yOf(bar.close)
                            if (i == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, h)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        if (chartType == ChartType.AREA) {
                            fillPath.lineTo(xOf(visibleBars.lastIndex), h)
                            fillPath.close()
                            drawPath(
                                fillPath,
                                Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
                            )
                        }
                        drawPath(linePath, lineColor, style = Stroke(width = 2.2.dp.toPx()))
                    }
                    ChartType.OHLC -> {
                        visibleBars.forEachIndexed { i, b ->
                            val x = xOf(i)
                            val col = if (b.close >= b.open) c.positive else c.negative
                            drawLine(col, Offset(x, yOf(b.high)), Offset(x, yOf(b.low)), 1.5f)
                            drawLine(col, Offset(x - slotW * 0.3f, yOf(b.open)), Offset(x, yOf(b.open)), 1.5f)
                            drawLine(col, Offset(x, yOf(b.close)), Offset(x + slotW * 0.3f, yOf(b.close)), 1.5f)
                        }
                    }
                    ChartType.CANDLESTICK, ChartType.HEIKIN_ASHI -> {
                        val bodyW = (slotW * 0.62f).coerceIn(2f, 14f)
                        visibleBars.forEachIndexed { i, b ->
                            val x = xOf(i)
                            val bull = b.close >= b.open
                            val col = if (bull) c.positive else c.negative
                            drawLine(col, Offset(x, yOf(b.high)), Offset(x, yOf(b.low)), 1.3f)
                            val top = yOf(max(b.open, b.close))
                            val bot = yOf(min(b.open, b.close))
                            drawRect(
                                color = col,
                                topLeft = Offset(x - bodyW / 2f, top),
                                size = Size(bodyW, (bot - top).coerceAtLeast(1.4f))
                            )
                        }
                    }
                }

                // Helper to plot overlay line
                fun drawOverlay(series: List<Double?>, color: Color, stroke: Float = 1.8f) {
                    if (series.isEmpty()) return
                    val path = Path()
                    var started = false
                    for (i in visibleBars.indices) {
                        val v = series.getOrNull(startIdx + i) ?: continue
                        val x = xOf(i)
                        val y = yOf(v)
                        if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                    }
                    if (started) drawPath(path, color, style = Stroke(width = stroke))
                }

                drawOverlay(sma20, Color(0xFF38BDF8), 2.1f)
                drawOverlay(sma50, Color(0xFFF59E0B), 2.1f)
                drawOverlay(sma200, Color(0xFFA855F7), 2.1f)
                drawOverlay(ema20, Color(0xFF2DD4BF), 1.8f)
                drawOverlay(vwap, Color(0xFFE879F9), 1.8f)
                if (bb != null) {
                    drawOverlay(bb.upper, Color(0xFF60A5FA).copy(alpha = 0.7f), 1.4f)
                    drawOverlay(bb.lower, Color(0xFF60A5FA).copy(alpha = 0.7f), 1.4f)
                }

                // User drawings
                drawings.forEach { d ->
                    val drawColor = Color(0xFFFACC15)
                    when (d.type) {
                        DrawingToolType.HORIZONTAL_LINE -> {
                            val y = yOf(d.startPrice)
                            drawLine(drawColor, Offset(0f, y), Offset(w, y), 2f, pathEffect = dash)
                        }
                        DrawingToolType.VERTICAL_LINE -> {
                            val local = d.startIndex - startIdx
                            if (local in 0 until count) {
                                val x = xOf(local)
                                drawLine(drawColor, Offset(x, 0f), Offset(x, h), 2f, pathEffect = dash)
                            }
                        }
                        DrawingToolType.TRENDLINE -> {
                            val x1 = xOf(d.startIndex - startIdx)
                            val y1 = yOf(d.startPrice)
                            val x2 = xOf(d.endIndex - startIdx)
                            val y2 = yOf(d.endPrice)
                            drawLine(drawColor, Offset(x1, y1), Offset(x2, y2), 2.4f)
                        }
                        DrawingToolType.FIBONACCI -> {
                            val lo = min(d.startPrice, d.endPrice)
                            val hi = max(d.startPrice, d.endPrice)
                            val levels = listOf(0.0, 0.236, 0.382, 0.5, 0.618, 0.786, 1.0)
                            levels.forEach { lv ->
                                val y = yOf(hi - (hi - lo) * lv)
                                drawLine(drawColor.copy(alpha = 0.7f), Offset(0f, y), Offset(w, y), 1.2f, pathEffect = dash)
                            }
                        }
                        DrawingToolType.NONE -> Unit
                    }
                }

                // Crosshair
                selectedIdx?.let { gi ->
                    val local = gi - startIdx
                    if (local in visibleBars.indices) {
                        val cx = xOf(local)
                        val cy = yOf(visibleBars[local].close)
                        drawLine(c.textMuted, Offset(cx, 0f), Offset(cx, h), 1.2f, pathEffect = dash)
                        drawLine(c.textMuted, Offset(0f, cy), Offset(w, cy), 1.2f, pathEffect = dash)
                        drawCircle(c.primary, radius = 4.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }

            // Right price axis labels
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(chartHeight)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                for (g in 0..4) {
                    val p = maxPrice - priceRange * g / 4.0
                    Text(
                        text = Formatters.formatNumber(p, 0),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = c.textMuted,
                        fontSize = 9.sp
                    )
                }
            }

            // Bottom date axis labels
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 52.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(visibleBars.first().dateLabel, style = MaterialTheme.typography.labelSmall, color = c.textMuted, fontSize = 9.sp)
                Text(visibleBars[visibleBars.size / 2].dateLabel, style = MaterialTheme.typography.labelSmall, color = c.textMuted, fontSize = 9.sp)
                Text(visibleBars.last().dateLabel, style = MaterialTheme.typography.labelSmall, color = c.textMuted, fontSize = 9.sp)
            }
        }

        // Sub-panel: Volume
        if (IndicatorType.VOLUME in enabledIndicators) {
            Spacer(Modifier.height(6.dp))
            Text("Volume", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val maxV = visibleBars.maxOf { it.volume }.coerceAtLeast(1L).toFloat()
                val slotW = size.width / visibleBars.size.coerceAtLeast(1)
                val bw = (slotW * 0.65f).coerceIn(2f, 12f)
                visibleBars.forEachIndexed { i, b ->
                    val bh = (b.volume / maxV) * size.height
                    val col = if (b.close >= b.open) c.positive.copy(alpha = 0.55f) else c.negative.copy(alpha = 0.55f)
                    drawRect(col, Offset((i + 0.5f) * slotW - bw / 2f, size.height - bh), Size(bw, bh))
                }
            }
        }

        // Sub-panel: RSI (14)
        if (IndicatorType.RSI in enabledIndicators && rsiSeries.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            val latestRsi = rsiSeries.lastOrNull()
            Text("RSI (14): ${Formatters.formatNumber(latestRsi)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.info)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                val y70 = size.height * 0.3f
                val y30 = size.height * 0.7f
                drawLine(c.negative.copy(alpha = 0.5f), Offset(0f, y70), Offset(size.width, y70), 1f, pathEffect = dash)
                drawLine(c.positive.copy(alpha = 0.5f), Offset(0f, y30), Offset(size.width, y30), 1f, pathEffect = dash)
                val path = Path()
                var started = false
                val slotW = size.width / visibleBars.size.coerceAtLeast(1)
                for (i in visibleBars.indices) {
                    val v = rsiSeries.getOrNull(startIdx + i) ?: continue
                    val x = (i + 0.5f) * slotW
                    val y = size.height * (1f - (v.toFloat() / 100f))
                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                }
                if (started) drawPath(path, c.info, style = Stroke(width = 2f))
            }
        }

        // Sub-panel: MACD
        if (IndicatorType.MACD in enabledIndicators && macdSeries != null) {
            Spacer(Modifier.height(6.dp))
            Text("MACD (12, 26, 9): ${Formatters.formatNumber(macdSeries.macd.lastOrNull())}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.warning)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val vals = (0 until visibleBars.size).mapNotNull { macdSeries.macd.getOrNull(startIdx + it) }
                val absMax = vals.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(0.5) ?: 1.0
                val midY = size.height / 2f
                drawLine(c.border, Offset(0f, midY), Offset(size.width, midY), 1f)
                val slotW = size.width / visibleBars.size.coerceAtLeast(1)
                val pathM = Path()
                var sm = false
                for (i in visibleBars.indices) {
                    val hVal = macdSeries.histogram.getOrNull(startIdx + i)
                    if (hVal != null) {
                        val bh = ((hVal / absMax) * (size.height * 0.42)).toFloat()
                        val col = if (hVal >= 0) c.positive.copy(alpha = 0.5f) else c.negative.copy(alpha = 0.5f)
                        drawRect(col, Offset((i + 0.5f) * slotW - 2f, if (bh >= 0) midY - bh else midY), Size(4f, kotlin.math.abs(bh)))
                    }
                    val mVal = macdSeries.macd.getOrNull(startIdx + i) ?: continue
                    val x = (i + 0.5f) * slotW
                    val y = midY - ((mVal / absMax) * (size.height * 0.42)).toFloat()
                    if (!sm) { pathM.moveTo(x, y); sm = true } else pathM.lineTo(x, y)
                }
                if (sm) drawPath(pathM, c.warning, style = Stroke(width = 1.8f))
            }
        }
    }
}
