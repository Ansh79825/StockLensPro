package com.stocklens.pro.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.stocklens.pro.core.model.ChartType
import com.stocklens.pro.core.model.DataMode
import com.stocklens.pro.core.model.IndicatorType
import com.stocklens.pro.core.model.ThemeMode
import com.stocklens.pro.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "stocklens_prefs")

@Singleton
class UserPreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DATA_MODE = stringPreferencesKey("data_mode")
        val DASHBOARD_ORDER = stringPreferencesKey("dashboard_order")
        val HIDDEN_SECTIONS = stringPreferencesKey("hidden_sections")
        val DEFAULT_CHART_TYPE = stringPreferencesKey("default_chart_type")
        val DEFAULT_INDICATORS = stringPreferencesKey("default_indicators")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val HAPTICS = booleanPreferencesKey("haptics")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val PAPER_CASH = doublePreferencesKey("paper_cash")
        val PAPER_REALIZED_PNL = doublePreferencesKey("paper_realized_pnl")
        val PAPER_FEES = doublePreferencesKey("paper_fees")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "") }.getOrDefault(ThemeMode.DARK)
        val dataMode = runCatching { DataMode.valueOf(prefs[Keys.DATA_MODE] ?: "") }.getOrDefault(DataMode.DEMO)
        val orderRaw = prefs[Keys.DASHBOARD_ORDER]
        val order = if (orderRaw.isNullOrBlank()) {
            UserPreferences.DEFAULT_DASHBOARD_SECTIONS
        } else {
            orderRaw.split(",").filter { it.isNotBlank() }
        }
        val hiddenRaw = prefs[Keys.HIDDEN_SECTIONS]
        val hidden = if (hiddenRaw.isNullOrBlank()) emptySet() else hiddenRaw.split(",").filter { it.isNotBlank() }.toSet()
        val chartType = runCatching { ChartType.valueOf(prefs[Keys.DEFAULT_CHART_TYPE] ?: "") }.getOrDefault(ChartType.CANDLESTICK)
        val indicatorsRaw = prefs[Keys.DEFAULT_INDICATORS]
        val indicators = if (indicatorsRaw.isNullOrBlank()) {
            setOf(IndicatorType.SMA_20, IndicatorType.VOLUME)
        } else {
            indicatorsRaw.split(",").mapNotNull { runCatching { IndicatorType.valueOf(it) }.getOrNull() }.toSet()
        }
        UserPreferences(
            themeMode = theme,
            dataMode = dataMode,
            dashboardSectionOrder = order,
            hiddenDashboardSections = hidden,
            defaultChartType = chartType,
            defaultIndicators = indicators,
            apiBaseUrl = prefs[Keys.API_BASE_URL] ?: "http://10.0.2.2:8000/api/v1/",
            userEmail = prefs[Keys.USER_EMAIL],
            isGuest = prefs[Keys.IS_GUEST] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            privacyMode = prefs[Keys.PRIVACY_MODE] ?: false
        )
    }

    val paperCashFlow: Flow<Triple<Double, Double, Double>> = context.dataStore.data.map { prefs ->
        Triple(
            prefs[Keys.PAPER_CASH] ?: 1_000_000.0,
            prefs[Keys.PAPER_REALIZED_PNL] ?: 0.0,
            prefs[Keys.PAPER_FEES] ?: 0.0
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDataMode(mode: DataMode) {
        context.dataStore.edit { it[Keys.DATA_MODE] = mode.name }
    }

    suspend fun setDashboardOrder(order: List<String>) {
        context.dataStore.edit { it[Keys.DASHBOARD_ORDER] = order.joinToString(",") }
    }

    suspend fun toggleSectionVisibility(sectionId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_SECTIONS]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (!current.add(sectionId)) current.remove(sectionId)
            prefs[Keys.HIDDEN_SECTIONS] = current.joinToString(",")
        }
    }

    suspend fun setDefaultChartType(type: ChartType) {
        context.dataStore.edit { it[Keys.DEFAULT_CHART_TYPE] = type.name }
    }

    suspend fun setDefaultIndicators(indicators: Set<IndicatorType>) {
        context.dataStore.edit { it[Keys.DEFAULT_INDICATORS] = indicators.joinToString(",") { i -> i.name } }
    }

    suspend fun setAuthSession(email: String?, isGuest: Boolean) {
        context.dataStore.edit { prefs ->
            if (email == null) prefs.remove(Keys.USER_EMAIL) else prefs[Keys.USER_EMAIL] = email
            prefs[Keys.IS_GUEST] = isGuest
        }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_MODE] = enabled }
    }

    suspend fun setApiBaseUrl(url: String) {
        context.dataStore.edit { it[Keys.API_BASE_URL] = url }
    }

    suspend fun updatePaperCash(cash: Double, realizedPnl: Double, fees: Double) {
        context.dataStore.edit {
            it[Keys.PAPER_CASH] = cash
            it[Keys.PAPER_REALIZED_PNL] = realizedPnl
            it[Keys.PAPER_FEES] = fees
        }
    }
}
