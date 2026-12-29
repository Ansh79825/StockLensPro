package com.stocklens.pro.feature.portfolio

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.charts.AllocationDonutChart
import com.stocklens.pro.core.charts.DualLineChart
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.EmptyStateView
import com.stocklens.pro.core.designsystem.MetricCell
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.SectionHeader
import com.stocklens.pro.core.designsystem.StockLensHairlineDivider
import com.stocklens.pro.core.designsystem.StockLensPrivacyToggle
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.PortfolioAnalyticsSummary
import com.stocklens.pro.core.model.PortfolioTransaction
import com.stocklens.pro.core.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class PortfolioUiState(
    val portfolioId: String = "pf_main",
    val portfolioName: String = "Core Equity Research",
    val transactions: List<PortfolioTransaction> = emptyList(),
    val analytics: PortfolioAnalyticsSummary? = null,
    val privacyMode: Boolean = false
)

@HiltViewModel
class PortfolioViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val uiState = combine(repo.portfolios, repo.portfolioTransactions, repo.userPreferences) { pfs, txs, prefs ->
        val active = pfs.firstOrNull()
        val pfTxs = if (active != null) txs.filter { it.portfolioId == active.id } else txs
        PortfolioUiState(
            portfolioId = active?.id ?: "pf_main",
            portfolioName = active?.name ?: "Core Equity Research",
            transactions = pfTxs,
            analytics = repo.calculatePortfolio(pfTxs),
            privacyMode = prefs.privacyMode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PortfolioUiState())

    fun togglePrivacy() {
        viewModelScope.launch { repo.setPrivacyMode(!uiState.value.privacyMode) }
    }

    fun addTx(symbol: String, type: TransactionType, qty: String, price: String, note: String) {
        val q = qty.toBigDecimalOrNull() ?: return
        val p = price.toBigDecimalOrNull() ?: return
        if (q <= BigDecimal.ZERO || p <= BigDecimal.ZERO) return
        viewModelScope.launch {
            repo.addTransaction(uiState.value.portfolioId, symbol, type, q, p, BigDecimal("20.00"), note)
        }
    }

    fun deleteTx(id: String) { viewModelScope.launch { repo.deleteTransaction(id) } }
    fun exportCsv(): String = repo.exportPortfolioCsv(uiState.value.transactions)
}

@Composable
fun PortfolioScreen(
    onStockClick: (String) -> Unit,
    viewModel: PortfolioViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = StockLensUi.colors
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf("Holdings") }
    var showAdd by remember { mutableStateOf(false) }
    var sym by remember { mutableStateOf("INFY") }
    var txType by remember { mutableStateOf(TransactionType.BUY) }
    var qty by remember { mutableStateOf("10") }
    var price by remember { mutableStateOf("1750") }
    var note by remember { mutableStateOf("") }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = c.surface,
            title = { Text("Add Transaction", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TransactionType.entries.forEach { tt ->
                            PillFilterChip(tt.label, txType == tt, { txType = tt })
                        }
                    }
                    OutlinedTextField(sym, { sym = it.uppercase() }, label = { Text("Symbol") }, singleLine = true)
                    OutlinedTextField(qty, { qty = it }, label = { Text("Quantity") }, singleLine = true)
                    OutlinedTextField(price, { price = it }, label = { Text("Price (₹)") }, singleLine = true)
                    OutlinedTextField(note, { note = it }, label = { Text("Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addTx(sym, txType, qty, price, note)
                    showAdd = false
                }, colors = ButtonDefaults.buttonColors(containerColor = c.primary)) { Text("Save") }
            },
            dismissButton = { TextButton({ showAdd = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Portfolio Analytics", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                    Text(state.portfolioName, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DataModeBadge(DataMode.DEMO)
                    StockLensPrivacyToggle(
                        privacyEnabled = state.privacyMode,
                        onToggle = { viewModel.togglePrivacy() }
                    )
                    IconButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "StockLens Pro Portfolio Export")
                            putExtra(Intent.EXTRA_TEXT, viewModel.exportCsv())
                        }
                        ctx.startActivity(Intent.createChooser(send, "Export Portfolio CSV"))
                    }) { Icon(Icons.Outlined.Share, "Export CSV", tint = c.textPrimary) }
                    IconButton(onClick = { showAdd = true }) { Icon(Icons.Rounded.Add, "Add Transaction", tint = c.primary) }
                }
            }
        }

        state.analytics?.let { a ->
            val hide = state.privacyMode
            fun mask(text: String) = if (hide) "₹••••••" else text
            item {
                TerminalCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Current Portfolio Value", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            Text(mask(Formatters.formatBigDecimalInr(a.currentValue)), style = MaterialTheme.typography.headlineLarge.merge(TabularNumberStyle), color = c.textPrimary)
                        }
                        PriceChangePill(a.absoluteReturnPct)
                    }
                    Spacer(Modifier.height(10.dp))
                    StockLensHairlineDivider()
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricCell("Invested", mask(Formatters.formatBigDecimalInr(a.investedCapital)))
                        MetricCell("Unrealized", mask(Formatters.formatBigDecimalInr(a.totalUnrealizedPnl)), valueColor = if (a.totalUnrealizedPnl.toDouble() >= 0) c.positive else c.negative)
                        MetricCell("XIRR", Formatters.formatPercent(a.xirrPct))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricCell("Daily P&L", mask(Formatters.formatBigDecimalInr(a.dailyPnl)), valueColor = if (a.dailyPnl.toDouble() >= 0) c.positive else c.negative)
                        MetricCell("Dividends", mask(Formatters.formatBigDecimalInr(a.totalDividends)))
                        MetricCell("Realized", mask(Formatters.formatBigDecimalInr(a.totalRealizedPnl)))
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillFilterChip("Holdings", tab == "Holdings", { tab = "Holdings" })
                    PillFilterChip("Analytics", tab == "Analytics", { tab = "Analytics" })
                    PillFilterChip("Transactions", tab == "Transactions", { tab = "Transactions" })
                }
            }

            if (tab == "Holdings") {
                if (a.holdings.isEmpty()) {
                    item { EmptyStateView("No holdings yet", "Tap + to log your first buy transaction.") }
                } else {
                    items(a.holdings, key = { it.symbol }) { h ->
                        TerminalCard(onClick = { onStockClick(h.symbol) }, contentPadding = PaddingValues(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${h.symbol} · ${h.weightPct}%", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text("${h.quantity.toPlainString()} sh @ ₹${h.avgCost}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Formatters.formatBigDecimalInr(h.currentValue), style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle), color = c.textPrimary)
                                    PriceChangePill(h.unrealizedPnlPct, compact = true)
                                }
                            }
                        }
                    }
                }
            } else if (tab == "Analytics") {
                if (a.equityCurve.size >= 2) {
                    item {
                        TerminalCard {
                            Text("Portfolio Equity Curve (30-bar snapshot)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            DualLineChart(a.equityCurve.map { it.second }, primaryLabel = "Portfolio Value")
                        }
                    }
                }
                if (a.sectorAllocation.isNotEmpty()) {
                    item {
                        TerminalCard {
                            Text("Sector Allocation", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            AllocationDonutChart(a.sectorAllocation)
                        }
                    }
                }
                item {
                    TerminalCard {
                        Text("Risk & Concentration Metrics", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricCell("Ann. Vol", Formatters.formatPercent(a.volatilityAnnualPct, false))
                            MetricCell("Max DD", Formatters.formatPercent(a.maxDrawdownPct))
                            MetricCell("Sharpe", Formatters.formatNumber(a.sharpeRatio))
                            MetricCell("HHI", Formatters.formatNumber(a.hhiConcentration, 0))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(a.methodologyNote, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                }
            } else {
                items(state.transactions, key = { it.id }) { tx ->
                    TerminalCard(contentPadding = PaddingValues(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${tx.type.label} · ${tx.symbol}", style = MaterialTheme.typography.titleMedium, color = if (tx.type == TransactionType.SELL) c.negative else c.primary)
                                Text("${tx.quantity} @ ₹${tx.price} · ${Formatters.formatDate(tx.dateEpochMillis)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = c.textSecondary)
                                if (tx.note.isNotBlank()) Text(tx.note, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            }
                            IconButton(onClick = { viewModel.deleteTx(tx.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete tx", tint = c.negative)
                            }
                        }
                    }
                }
            }
        }
    }
}
