package com.stocklens.pro.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.EmptyStateView
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.StockSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val query = MutableStateFlow("")
    val exchangeFilter = MutableStateFlow("ALL")
    val recentSearches = repo.recentSearches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val results: StateFlow<List<StockSummary>> = combine(
        query.debounce(180),
        exchangeFilter
    ) { q, ex ->
        repo.searchStocks(q, ex)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repo.searchStocks("", "ALL"))

    val trendingSymbols = listOf("INFY", "HDFCBANK", "TCS", "RELIANCE", "TRENT", "HAL", "ZOMATO", "SUNPHARMA")

    fun recordSearch(q: String) {
        viewModelScope.launch { repo.addRecentSearch(q) }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clearRecentSearches() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onStockClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val c = StockLensUi.colors
    val q by viewModel.query.collectAsStateWithLifecycle()
    val ex by viewModel.exchangeFilter.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val recent by viewModel.recentSearches.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(c.background).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.textPrimary)
            }
            OutlinedTextField(
                value = q,
                onValueChange = { viewModel.query.value = it },
                placeholder = { Text("Symbol, company, ISIN, sector…", color = c.textMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = c.textMuted) },
                trailingIcon = {
                    if (q.isNotEmpty()) {
                        IconButton(onClick = { viewModel.query.value = "" }) {
                            Icon(Icons.Rounded.Close, "Clear", tint = c.textMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surface,
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.border,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "NSE", "BSE").forEach { f ->
                PillFilterChip(f, ex == f, { viewModel.exchangeFilter.value = f })
            }
        }

        Spacer(Modifier.height(10.dp))

        if (q.isBlank()) {
            if (recent.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                    Text("Clear", style = MaterialTheme.typography.labelMedium, color = c.primary, modifier = Modifier.clickable { viewModel.clearHistory() })
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recent.forEach { term ->
                        PillFilterChip(term, false, { viewModel.query.value = term })
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Text("Trending", style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                viewModel.trendingSymbols.forEach { sym ->
                    PillFilterChip(sym, false, { viewModel.recordSearch(sym); onStockClick(sym) })
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (results.isEmpty()) {
            EmptyStateView("No matching stocks", "Try another symbol, ISIN, sector, or switch exchange filter.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.symbol }) { s ->
                    TerminalCard(
                        onClick = {
                            viewModel.recordSearch(q.ifBlank { s.symbol })
                            onStockClick(s.symbol)
                        },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(highlightText(s.symbol, q, c.primary), style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text(s.exchange.displayName, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                    Text(s.sector, style = MaterialTheme.typography.labelSmall, color = c.info)
                                }
                                Text(highlightText(s.companyName, q, c.primary), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                Text("ISIN: ${s.isin} · ${s.industry}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.formatPrice(s.price), style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle), color = c.textPrimary)
                                Spacer(Modifier.height(2.dp))
                                PriceChangePill(s.changePercent, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun highlightText(text: String, query: String, color: androidx.compose.ui.graphics.Color) = buildAnnotatedString {
    val q = query.trim()
    val idx = if (q.isNotEmpty()) text.indexOf(q, ignoreCase = true) else -1
    if (idx >= 0) {
        append(text.substring(0, idx))
        withStyle(SpanStyle(color = color, fontWeight = FontWeight.ExtraBold)) {
            append(text.substring(idx, idx + q.length))
        }
        append(text.substring(idx + q.length))
    } else {
        append(text)
    }
}
