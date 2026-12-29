package com.stocklens.pro.feature.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.EmptyStateView
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.SparklineCanvas
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.StockSummary
import com.stocklens.pro.core.model.Watchlist
import com.stocklens.pro.core.model.WatchlistItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val watchlists: List<Watchlist> = emptyList(),
    val items: List<WatchlistItem> = emptyList(),
    val stocksBySymbol: Map<String, StockSummary> = emptyMap()
)

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val uiState = combine(repo.watchlists, repo.watchlistItems) { wls, items ->
        WatchlistUiState(wls, items, repo.getAllStocks().associateBy { it.symbol })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WatchlistUiState(stocksBySymbol = repo.getAllStocks().associateBy { it.symbol }))

    fun dynamicMatches(expr: String): List<StockSummary> = repo.executeScreener(expr)
    fun createWatchlist(name: String, expr: String?) { viewModelScope.launch { repo.createWatchlist(name, expr) } }
    fun addSymbol(wlId: String, symbol: String, tag: String) { viewModelScope.launch { repo.addToWatchlist(wlId, symbol.uppercase(), tag) } }
    fun removeSymbol(wlId: String, symbol: String) { viewModelScope.launch { repo.removeFromWatchlist(wlId, symbol) } }
    fun move(wlId: String, symbol: String, dir: Int) { viewModelScope.launch { repo.moveWatchlistItem(wlId, symbol, dir) } }
}

@Composable
fun WatchlistScreen(
    onStockClick: (String) -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = StockLensUi.colors
    var selectedWlId by remember(state.watchlists) { mutableStateOf(state.watchlists.firstOrNull()?.id) }
    var showCreate by remember { mutableStateOf(false) }
    var showAddStock by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newExpr by remember { mutableStateOf("") }
    var addSym by remember { mutableStateOf("") }
    var addTag by remember { mutableStateOf("Focus") }

    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val activeWl = state.watchlists.find { it.id == selectedWlId } ?: state.watchlists.firstOrNull()

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = c.surface,
            title = { Text("New Watchlist", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Watchlist Name") }, singleLine = true)
                    OutlinedTextField(newExpr, { newExpr = it }, label = { Text("Dynamic Screener Rule (optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) viewModel.createWatchlist(newName, newExpr)
                    newName = ""; newExpr = ""; showCreate = false
                }, colors = ButtonDefaults.buttonColors(containerColor = c.primary)) { Text("Create") }
            },
            dismissButton = { TextButton({ showCreate = false }) { Text("Cancel") } }
        )
    }

    if (showAddStock && activeWl != null) {
        AlertDialog(
            onDismissRequest = { showAddStock = false },
            containerColor = c.surface,
            title = { Text("Add to ${activeWl.name}", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(addSym, { addSym = it.uppercase() }, label = { Text("Symbol (e.g. TATAMOTORS)") }, singleLine = true)
                    OutlinedTextField(addTag, { addTag = it }, label = { Text("Tag") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (addSym.isNotBlank() && state.stocksBySymbol.containsKey(addSym.trim())) {
                        viewModel.addSymbol(activeWl.id, addSym.trim(), addTag)
                    }
                    addSym = ""; showAddStock = false
                }, colors = ButtonDefaults.buttonColors(containerColor = c.primary)) { Text("Add") }
            },
            dismissButton = { TextButton({ showAddStock = false }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = c.background,
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { innerPad ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background).padding(innerPad),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Watchlists", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                    Text("Static & dynamic screener-backed lists", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DataModeBadge(DataMode.DEMO)
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Rounded.Add, "New Watchlist", tint = c.primary) }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.watchlists.forEach { wl ->
                    PillFilterChip(
                        label = if (wl.isDynamic) "⚡ ${wl.name}" else wl.name,
                        selected = activeWl?.id == wl.id,
                        onClick = { selectedWlId = wl.id }
                    )
                }
            }
        }

        if (activeWl == null) {
            item { EmptyStateView("No watchlists", "Create a watchlist to track stocks offline.") }
        } else if (activeWl.isDynamic && activeWl.dynamicExpression != null) {
            val matches = viewModel.dynamicMatches(activeWl.dynamicExpression!!)
            item {
                TerminalCard {
                    Text("Dynamic Rule: ${activeWl.dynamicExpression}", style = MaterialTheme.typography.labelSmall, color = c.info)
                    Text("${matches.size} auto-matched stocks", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                }
            }
            items(matches, key = { it.symbol }) { s ->
                WatchlistStockCard(s, tag = "Auto", isDynamic = true, onClick = { onStockClick(s.symbol) }, onUp = {}, onDown = {}, onDelete = {})
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showAddStock = true }) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp), tint = c.primary)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Symbol", color = c.primary)
                    }
                }
            }
            val wlItems = state.items.filter { it.watchlistId == activeWl.id }.sortedBy { it.sortOrder }
            if (wlItems.isEmpty()) {
                item { EmptyStateView("Empty watchlist", "Tap Add Symbol to track research ideas.") }
            } else {
                items(wlItems, key = { "${it.watchlistId}_${it.symbol}" }) { item ->
                    val stock = state.stocksBySymbol[item.symbol] ?: return@items
                    WatchlistStockCard(
                        stock = stock,
                        tag = item.tag,
                        isDynamic = false,
                        onClick = { onStockClick(stock.symbol) },
                        onUp = { viewModel.move(activeWl.id, stock.symbol, -1) },
                        onDown = { viewModel.move(activeWl.id, stock.symbol, 1) },
                        onDelete = {
                            val removedSym = stock.symbol
                            val removedTag = item.tag
                            val wlId = activeWl.id
                            viewModel.removeSymbol(wlId, removedSym)
                            scope.launch {
                                val res = snackbarHost.showSnackbar(
                                    message = "Removed $removedSym from ${activeWl.name}",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    viewModel.addSymbol(wlId, removedSym, removedTag)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun WatchlistStockCard(
    stock: StockSummary,
    tag: String,
    isDynamic: Boolean,
    onClick: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onDelete: () -> Unit
) {
    val c = StockLensUi.colors
    TerminalCard(onClick = onClick, contentPadding = PaddingValues(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.2f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stock.symbol, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    if (tag.isNotBlank()) Text(tag, style = MaterialTheme.typography.labelSmall, color = c.info)
                }
                Text(stock.companyName, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
            SparklineCanvas(stock.sparkline, stock.changePercent >= 0, Modifier.width(50.dp).height(24.dp))
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(Formatters.formatPrice(stock.price), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = c.textPrimary)
                PriceChangePill(stock.changePercent, compact = true)
            }
        }
        if (!isDynamic) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Icon(Icons.Rounded.ArrowUpward, "Move up", tint = c.textMuted, modifier = Modifier.size(18.dp).clickable { onUp() })
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Rounded.ArrowDownward, "Move down", tint = c.textMuted, modifier = Modifier.size(18.dp).clickable { onDown() })
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Rounded.DeleteOutline, "Remove", tint = c.negative, modifier = Modifier.size(18.dp).clickable { onDelete() })
            }
        }
    }
}
