package com.stocklens.pro.feature.screener

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.data.ScreenerExpressionParser
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.EmptyStateView
import com.stocklens.pro.core.designsystem.MetricCell
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.PriceChangePill
import com.stocklens.pro.core.designsystem.StockLensAnimatedCount
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TabularNumberStyle
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.SavedScreener
import com.stocklens.pro.core.model.ScreenerPreset
import com.stocklens.pro.core.model.ScreenerSortField
import com.stocklens.pro.core.model.StockSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScreenerUiState(
    val expression: String = "MarketCap > 10000 Cr AND ROCE > 20 AND DebtToEquity < 0.5",
    val validationError: String? = null,
    val matches: List<StockSummary> = emptyList(),
    val sortField: ScreenerSortField = ScreenerSortField.MARKET_CAP,
    val descending: Boolean = true,
    val searchWithin: String = "",
    val compactMode: Boolean = false,
    val activePresetNote: String? = null,
    val savedScreeners: List<SavedScreener> = emptyList()
)

@HiltViewModel
class ScreenerViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val expression = MutableStateFlow("MarketCap > 10000 Cr AND ROCE > 20 AND DebtToEquity < 0.5")
    val sortField = MutableStateFlow(ScreenerSortField.MARKET_CAP)
    val descending = MutableStateFlow(true)
    val searchWithin = MutableStateFlow("")
    val compactMode = MutableStateFlow(false)
    val activePresetNote = MutableStateFlow<String?>(null)

    val presets: List<ScreenerPreset> = ScreenerExpressionParser.PRESET_SCREENERS
    val supportedFields = ScreenerExpressionParser.SUPPORTED_FIELDS

    val uiState: StateFlow<ScreenerUiState> = combine(
        expression, sortField, descending, searchWithin,
        combine(compactMode, activePresetNote, repo.savedScreeners) { comp, note, saved -> Triple(comp, note, saved) }
    ) { expr, sort, desc, inner, (comp, note, saved) ->
        val err = repo.validateScreener(expr)
        val raw = if (err == null) repo.executeScreener(expr) else emptyList()
        val filtered = if (inner.isBlank()) raw else raw.filter {
            it.symbol.contains(inner, true) || it.companyName.contains(inner, true) || it.sector.contains(inner, true)
        }
        val sorted = sortMatches(filtered, sort, desc)
        ScreenerUiState(expr, err, sorted, sort, desc, inner, comp, note, saved)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScreenerUiState())

    private fun sortMatches(list: List<StockSummary>, f: ScreenerSortField, desc: Boolean): List<StockSummary> {
        val comparator = compareBy<StockSummary> {
            when (f) {
                ScreenerSortField.MARKET_CAP -> it.fundamentals.marketCapCr
                ScreenerSortField.PRICE -> it.price
                ScreenerSortField.CHANGE_PCT -> it.changePercent
                ScreenerSortField.PE -> it.fundamentals.pe ?: Double.MAX_VALUE
                ScreenerSortField.ROCE -> it.fundamentals.roce ?: -999.0
                ScreenerSortField.ROE -> it.fundamentals.roe ?: -999.0
                ScreenerSortField.REVENUE_GROWTH_3Y -> it.fundamentals.revenueGrowth3Y ?: -999.0
                ScreenerSortField.DEBT_TO_EQUITY -> it.fundamentals.debtToEquity ?: 999.0
                ScreenerSortField.RSI -> it.technicals.rsi14 ?: -1.0
                ScreenerSortField.VOLUME -> it.volume.toDouble()
                ScreenerSortField.DIVIDEND_YIELD -> it.fundamentals.dividendYield ?: -1.0
            }
        }
        return if (desc) list.sortedWith(comparator.reversed()) else list.sortedWith(comparator)
    }

    fun applyPreset(preset: ScreenerPreset) {
        expression.value = preset.expression
        activePresetNote.value = "${preset.name}: ${preset.description} (${preset.educationalNote})"
    }

    fun appendClause(clause: String) {
        val cur = expression.value.trim()
        expression.value = if (cur.isEmpty()) clause else "$cur AND $clause"
    }

    fun saveCurrentScreener(name: String, desc: String) {
        if (name.isBlank() || uiState.value.validationError != null) return
        viewModelScope.launch { repo.saveScreener(name, expression.value, desc) }
    }

    fun deleteSaved(id: String) {
        viewModelScope.launch { repo.deleteScreener(id) }
    }

    fun exportCsv(): String = repo.exportStocksCsv(uiState.value.matches)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenerScreen(
    onStockClick: (String) -> Unit,
    viewModel: ScreenerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = StockLensUi.colors
    val ctx = LocalContext.current
    var modeTab by remember { mutableStateOf("Builder") } // Builder | Presets | Saved
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var saveDesc by remember { mutableStateOf("") }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = c.surface,
            title = { Text("Save Screener", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it },
                        label = { Text("Screener Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = saveDesc,
                        onValueChange = { saveDesc = it },
                        label = { Text("Notes (optional)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentScreener(saveName, saveDesc)
                        saveName = ""; saveDesc = ""
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Stock Screener", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Safe AST query engine ·", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                        StockLensAnimatedCount("${state.matches.size} matches")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DataModeBadge(DataMode.DEMO)
                    IconButton(onClick = {
                        val csv = viewModel.exportCsv()
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "StockLens Pro Screener Export")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        ctx.startActivity(Intent.createChooser(send, "Export CSV"))
                    }) {
                        Icon(Icons.Outlined.Share, "Export CSV", tint = c.primary)
                    }
                }
            }
        }

        // Sub-tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillFilterChip("Query Builder", modeTab == "Builder", { modeTab = "Builder" })
                PillFilterChip("Presets (${viewModel.presets.size})", modeTab == "Presets", { modeTab = "Presets" })
                PillFilterChip("Saved (${state.savedScreeners.size})", modeTab == "Saved", { modeTab = "Saved" })
            }
        }

        if (modeTab == "Presets") {
            items(viewModel.presets, key = { it.id }) { preset ->
                TerminalCard(
                    onClick = {
                        viewModel.applyPreset(preset)
                        modeTab = "Builder"
                    },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(preset.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(preset.category, style = MaterialTheme.typography.labelSmall, color = c.primary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(preset.description, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        preset.expression,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = c.info,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(c.background).padding(8.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Note: ${preset.educationalNote}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                }
            }
        } else if (modeTab == "Saved") {
            if (state.savedScreeners.isEmpty()) {
                item { EmptyStateView("No saved screeners", "Build a query and tap Save to store it offline.") }
            } else {
                items(state.savedScreeners, key = { it.id }) { saved ->
                    TerminalCard(
                        onClick = {
                            viewModel.expression.value = saved.expression
                            modeTab = "Builder"
                        }
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(saved.name, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                if (saved.description.isNotBlank()) Text(saved.description, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                Spacer(Modifier.height(4.dp))
                                Text(saved.expression, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = c.info, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { viewModel.deleteSaved(saved.id) }) {
                                Icon(Icons.Outlined.Delete, "Delete", tint = c.negative)
                            }
                        }
                    }
                }
            }
        } else {
            // Expression Editor
            item {
                TerminalCard {
                    Text("Expression Editor (AND / OR / NOT / BETWEEN / CROSSES ABOVE)", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = state.expression,
                        onValueChange = { viewModel.expression.value = it; viewModel.activePresetNote.value = null },
                        isError = state.validationError != null,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, color = c.textPrimary),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.primary,
                            unfocusedBorderColor = c.border,
                            errorBorderColor = c.negative
                        )
                    )
                    if (state.validationError != null) {
                        Text(state.validationError!!, style = MaterialTheme.typography.labelSmall, color = c.negative, modifier = Modifier.padding(top = 4.dp))
                    } else {
                        Text("✓ Valid AST · Never executes raw SQL", style = MaterialTheme.typography.labelSmall, color = c.positive, modifier = Modifier.padding(top = 4.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    // Quick Visual Condition Builders
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "+ PE < 25" to "PE < 25",
                            "+ ROE > 18" to "ROE > 18",
                            "+ D/E < 0.5" to "DebtToEquity < 0.5",
                            "+ RSI 40–65" to "RSI14 BETWEEN 40 AND 65",
                            "+ Div > 1.5%" to "DividendYield > 1.5",
                            "+ SMA50 > SMA200" to "SMA50 > SMA200"
                        ).forEach { (lbl, clause) ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(c.surfaceElevated)
                                    .border(1.dp, c.border, RoundedCornerShape(6.dp))
                                    .clickable { viewModel.appendClause(clause) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showSaveDialog = true },
                            enabled = state.validationError == null,
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { viewModel.expression.value = "MarketCap > 0" },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("Reset") }
                    }
                }
            }

            state.activePresetNote?.let { note ->
                item {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.primaryMuted).padding(10.dp)
                    ) {
                        Text(note, style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                    }
                }
            }

            // Sort, filter within results, compact toggle
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.searchWithin,
                        onValueChange = { viewModel.searchWithin.value = it },
                        placeholder = { Text("Filter results…", style = MaterialTheme.typography.labelMedium) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.primary, unfocusedBorderColor = c.border)
                    )
                    IconButton(onClick = { viewModel.compactMode.value = !state.compactMode }) {
                        Icon(
                            if (state.compactMode) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewStream,
                            "Toggle density",
                            tint = c.textPrimary
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScreenerSortField.entries.forEach { sf ->
                        PillFilterChip(
                            label = if (state.sortField == sf) "${sf.label} ${if (state.descending) "↓" else "↑"}" else sf.label,
                            selected = state.sortField == sf,
                            onClick = {
                                if (state.sortField == sf) viewModel.descending.value = !state.descending
                                else viewModel.sortField.value = sf
                            }
                        )
                    }
                }
            }

            if (state.matches.isEmpty()) {
                item { EmptyStateView("No stocks matched", "Relax one or more filters or pick an educational preset.") }
            } else {
                items(state.matches, key = { it.symbol }) { s ->
                    TerminalCard(
                        onClick = { onStockClick(s.symbol) },
                        contentPadding = PaddingValues(if (state.compactMode) 10.dp else 12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(s.symbol, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text(s.sector, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                                if (!state.compactMode) {
                                    Text(s.companyName, style = MaterialTheme.typography.labelMedium, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Formatters.formatPrice(s.price), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = c.textPrimary)
                                PriceChangePill(s.changePercent, compact = true)
                            }
                        }
                        if (!state.compactMode) {
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MetricCell("MCap", Formatters.formatMarketCapCr(s.fundamentals.marketCapCr))
                                MetricCell("P/E", Formatters.formatNumber(s.fundamentals.pe, 1))
                                MetricCell("ROCE", Formatters.formatPercent(s.fundamentals.roce, false))
                                MetricCell("D/E", Formatters.formatNumber(s.fundamentals.debtToEquity))
                                MetricCell("RSI", Formatters.formatNumber(s.technicals.rsi14, 1))
                            }
                        }
                    }
                }
            }
        }
    }
}
