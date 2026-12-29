package com.stocklens.pro.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stocklens.pro.core.data.StockLensRepository
import com.stocklens.pro.core.designsystem.DataModeBadge
import com.stocklens.pro.core.designsystem.PillFilterChip
import com.stocklens.pro.core.designsystem.StockLensHairlineDivider
import com.stocklens.pro.core.designsystem.StockLensPrivacyToggle
import com.stocklens.pro.core.designsystem.StockLensThemePreviewCard
import com.stocklens.pro.core.designsystem.StockLensUi
import com.stocklens.pro.core.designsystem.TerminalCard
import com.stocklens.pro.core.model.ThemeMode
import com.stocklens.pro.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: StockLensRepository
) : ViewModel() {
    val prefs = repo.userPreferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())
    fun setTheme(m: ThemeMode) { viewModelScope.launch { repo.setThemeMode(m) } }
    fun setHaptics(e: Boolean) { viewModelScope.launch { repo.setHaptics(e) } }
    fun toggleSection(id: String) { viewModelScope.launch { repo.toggleDashboardSection(id) } }
    fun setPrivacyMode(e: Boolean) { viewModelScope.launch { repo.setPrivacyMode(e) } }
    fun saveApiUrl(url: String) { viewModelScope.launch { repo.setApiBaseUrl(url) } }
    fun signInEmail(email: String) { viewModelScope.launch { repo.signInDemoEmail(email) } }
    fun continueGuest() { viewModelScope.launch { repo.continueAsGuest() } }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val c = StockLensUi.colors
    var emailInput by remember { mutableStateOf("") }
    var apiInput by remember(prefs.apiBaseUrl) { mutableStateOf(prefs.apiBaseUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = c.textPrimary) }
                Text("Settings & Preferences", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
            }
        }

        item {
            TerminalCard {
                Text("Appearance Theme", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { m ->
                        StockLensThemePreviewCard(
                            mode = m,
                            selected = prefs.themeMode == m,
                            onClick = { viewModel.setTheme(m) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            TerminalCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Portfolio Privacy Mode", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("Mask monetary balances as ₹••••••", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                    Switch(checked = prefs.privacyMode, onCheckedChange = { viewModel.setPrivacyMode(it) })
                }
            }
        }

        item {
            TerminalCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Market Data Mode", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    DataModeBadge(prefs.dataMode)
                }
                Spacer(Modifier.height(4.dp))
                Text(prefs.dataMode.description, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(apiInput, { apiInput = it }, label = { Text("FastAPI Backend URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { viewModel.saveApiUrl(apiInput) }) { Text("Update Backend URL") }
            }
        }

        item {
            TerminalCard {
                Text("Account & Authentication", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text(
                    if (prefs.isGuest) "Signed in as Guest (Local Offline Mode)" else "Signed in: ${prefs.userEmail}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                if (prefs.isGuest) {
                    OutlinedTextField(emailInput, { emailInput = it }, label = { Text("Email (Demo session)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { if (emailInput.contains("@")) { viewModel.signInEmail(emailInput); emailInput = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                    ) { Text("Sign In with Email") }
                } else {
                    OutlinedButton(onClick = { viewModel.continueGuest() }) { Text("Sign Out to Guest Mode") }
                }
            }
        }

        item {
            TerminalCard {
                Text("Dashboard Sections", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(6.dp))
                val labels = mapOf(
                    "indices" to "Market Indices Ticker",
                    "breadth" to "Market Breadth & VIX",
                    "portfolio_preview" to "Portfolio Preview",
                    "movers" to "Market Movers",
                    "sectors" to "Sector Rotation",
                    "watchlist_preview" to "Watchlist Preview",
                    "events" to "Corporate Events",
                    "news" to "Market News Feed",
                    "recent" to "Recently Viewed"
                )
                UserPreferences.DEFAULT_DASHBOARD_SECTIONS.forEach { sec ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(labels[sec] ?: sec, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Switch(
                            checked = sec !in prefs.hiddenDashboardSections,
                            onCheckedChange = { viewModel.toggleSection(sec) }
                        )
                    }
                }
            }
        }

        item {
            TerminalCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic Feedback", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    Switch(checked = prefs.hapticsEnabled, onCheckedChange = { viewModel.setHaptics(it) })
                }
            }
        }

        item {
            TerminalCard {
                Text("About StockLens Pro", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Version 2.0.0 · Created by Ansh Gupta\nNative Kotlin + Jetpack Compose + Material 3 + Hilt + Room + Compose Canvas Charts.\n\nDesign System v2: Refined dark/AMOLED/light/system themes, centralized motion tokens, adaptive tablet navigation & portfolio privacy mode.\n\nDisclaimer: StockLens Pro is an educational financial research & paper-trading platform. It is NOT a registered investment advisor or real-money brokerage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary
                )
            }
        }
    }
}
