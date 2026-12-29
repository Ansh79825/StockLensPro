package com.stocklens.pro.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_stocks")
data class CachedStockEntity(
    @PrimaryKey val symbol: String,
    val companyName: String,
    val exchange: String,
    val sector: String,
    val price: Double,
    val changePercent: Double,
    val marketCapCr: Double,
    val updatedAtUtc: Long
)

@Entity(tableName = "saved_screeners")
data class SavedScreenerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val expression: String,
    val description: String,
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
    val lastMatchCount: Int
)

@Entity(tableName = "watchlists")
data class WatchlistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDynamic: Boolean,
    val dynamicExpression: String?,
    val createdAtUtc: Long
)

@Entity(
    tableName = "watchlist_items",
    primaryKeys = ["watchlistId", "symbol"]
)
data class WatchlistItemEntity(
    val watchlistId: String,
    val symbol: String,
    val sortOrder: Int,
    val tag: String,
    val note: String,
    val addedAtUtc: Long
)

@Entity(tableName = "portfolios")
data class PortfolioEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val createdAtUtc: Long
)

@Entity(tableName = "portfolio_transactions")
data class PortfolioTransactionEntity(
    @PrimaryKey val id: String,
    val portfolioId: String,
    val symbol: String,
    val type: String,
    val quantity: String,
    val price: String,
    val fees: String,
    val dateEpochMillis: Long,
    val note: String
)

@Entity(tableName = "paper_orders")
data class PaperOrderEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val side: String,
    val orderType: String,
    val quantity: Int,
    val triggerPrice: Double?,
    val filledPrice: Double?,
    val brokerage: Double,
    val status: String,
    val journalNote: String,
    val createdAtUtc: Long,
    val filledAtUtc: Long?
)

@Entity(tableName = "price_alerts")
data class PriceAlertEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val conditionType: String,
    val threshold: Double,
    val cooldownMinutes: Int,
    val enabled: Boolean,
    val lastTriggeredUtc: Long?,
    val note: String,
    val createdAtUtc: Long
)

@Entity(tableName = "alert_events")
data class AlertEventEntity(
    @PrimaryKey val id: String,
    val alertId: String,
    val symbol: String,
    val message: String,
    val triggeredAtUtc: Long
)

@Entity(tableName = "research_notes")
data class ResearchNoteEntity(
    @PrimaryKey val symbol: String,
    val content: String,
    val updatedAtUtc: Long
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAtUtc: Long
)

@Entity(tableName = "bookmarked_news")
data class BookmarkedNewsEntity(
    @PrimaryKey val articleId: String,
    val savedAtUtc: Long
)

@Entity(tableName = "chart_drawings")
data class ChartDrawingEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val type: String,
    val startIndex: Int,
    val startPrice: Double,
    val endIndex: Int,
    val endPrice: Double,
    val label: String
)

@Entity(tableName = "recently_viewed")
data class RecentlyViewedEntity(
    @PrimaryKey val symbol: String,
    val viewedAtUtc: Long
)
