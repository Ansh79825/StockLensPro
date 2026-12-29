package com.stocklens.pro.feature.markets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.stocklens.pro.core.charts.MarketTreemapHeatmap
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.MetricCell
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.SectionHeader
import com.stocklens.pro.core.designsystem.StockLensHairlineDivider
import com.stocklens.pro.core.designsystem.StockLensSectorPerformanceRow
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.HeatmapPeriod
import com.stocklens.pro.core.model.SectorSummary
import com.stocklens.pro.core.model.StockSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MarketsViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val allStocks: List<StockSummary> = repo.getAllStocks()
    val sectors: List<SectorSummary> = repo.getSectors()
}

@Composable
fun MarketsScreen(
    onStockClick: (String) -> Unit,
    viewModel: MarketsViewModel = hiltViewModel()
) {
    val c = StockLensUi.colors
    var period by remember { mutableStateOf(HeatmapPeriod.DAY) }
    var selectedSector by remember { mutableStateOf("ALL") }

    val filteredStocks = remember(selectedSector) {
        if (selectedSector == "ALL") viewModel.allStocks
        else viewModel.allStocks.filter { it.sector == selectedSector }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Markets & Heatmap", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                    Text("Market-cap weighted treemap & sector rotation", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                }
                DataModeBadge(DataMode.DEMO)
            }
        }

        // Period selector
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HeatmapPeriod.entries.forEach { p ->
                    PillFilterChip(p.label, period == p, { period = p })
                }
            }
        }

        // Sector filter
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PillFilterChip("All Sectors", selectedSector == "ALL", { selectedSector = "ALL" })
                viewModel.sectors.forEach { sec ->
                    PillFilterChip(sec.name, selectedSector == sec.name, { selectedSector = sec.name })
                }
            }
        }

        // Interactive Treemap Heatmap
        item {
            MarketTreemapHeatmap(
                stocks = filteredStocks,
                period = period,
                onStockClick = onStockClick
            )
        }

        item {
            SectionHeader("Sector Rotation Bars", subtitle = "Tap any sector to zoom heatmap")
        }

        item {
            val maxAbs = viewModel.sectors.maxOfOrNull { kotlin.math.abs(it.change1D) } ?: 1.0
            TerminalCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                viewModel.sectors.forEachIndexed { i, sec ->
                    StockLensSectorPerformanceRow(
                        name = sec.name,
                        changePct = sec.change1D,
                        maxAbsChange = maxAbs,
                        leadSymbol = sec.leadingSymbol,
                        onClick = { selectedSector = if (selectedSector == sec.name) "ALL" else sec.name }
                    )
                    if (i < viewModel.sectors.lastIndex) StockLensHairlineDivider(alpha = 0.55f)
                }
            }
        }

        item {
            SectionHeader("Sector Intelligence Details")
        }

        items(viewModel.sectors, key = { it.name }) { sec ->
            TerminalCard(
                onClick = { selectedSector = if (selectedSector == sec.name) "ALL" else sec.name },
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(sec.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(
                            "A/D: ${sec.advances}/${sec.declines} · Lead: ${sec.leadingSymbol} · Lag: ${sec.laggingSymbol}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted
                        )
                    }
                    PriceChangePill(sec.change1D, compact = true)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCell("1W", Formatters.formatPercent(sec.change1W), valueColor = if (sec.change1W >= 0) c.positive else c.negative)
                    MetricCell("1M", Formatters.formatPercent(sec.change1M), valueColor = if (sec.change1M >= 0) c.positive else c.negative)
                    MetricCell("Alpha vs Nifty", Formatters.formatPercent(sec.benchmarkAlpha1M))
                    MetricCell("Avg P/E", "${Formatters.formatNumber(sec.avgPe, 1)}x")
                }
            }
        }

        if (selectedSector != "ALL") {
            item { SectionHeader("$selectedSector Constituents (${filteredStocks.size})") }
            item {
                TerminalCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    filteredStocks.forEachIndexed { idx, s ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onStockClick(s.symbol) }.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(s.symbol, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.SemiBold)
                                Text(s.industry, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.formatPrice(s.price), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = c.textPrimary)
                                PriceChangePill(s.changePercent, compact = true)
                            }
                        }
                        if (idx < filteredStocks.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha = 0.6f)))
                    }
                }
            }
        }
    }
}
