package com.stocklens.pro.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface StockLensDao {
    // Cached Stocks
    @Query("SELECT * FROM cached_stocks ORDER BY marketCapCr DESC")
    fun observeCachedStocks(): Flow<List<CachedStockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedStocks(items: List<CachedStockEntity>)

    // Saved Screeners
    @Query("SELECT * FROM saved_screeners ORDER BY updatedAtUtc DESC")
    fun observeSavedScreeners(): Flow<List<SavedScreenerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedScreener(item: SavedScreenerEntity)

    @Query("DELETE FROM saved_screeners WHERE id = :id")
    suspend fun deleteSavedScreener(id: String)

    // Watchlists
    @Query("SELECT * FROM watchlists ORDER BY createdAtUtc ASC")
    fun observeWatchlists(): Flow<List<WatchlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlist(item: WatchlistEntity)

    @Query("DELETE FROM watchlists WHERE id = :id")
    suspend fun deleteWatchlist(id: String)

    @Query("SELECT * FROM watchlist_items ORDER BY sortOrder ASC")
    fun observeAllWatchlistItems(): Flow<List<WatchlistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlistItem(item: WatchlistItemEntity)

    @Query("DELETE FROM watchlist_items WHERE watchlistId = :watchlistId AND symbol = :symbol")
    suspend fun deleteWatchlistItem(watchlistId: String, symbol: String)

    // Portfolios
    @Query("SELECT * FROM portfolios ORDER BY createdAtUtc ASC")
    fun observePortfolios(): Flow<List<PortfolioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPortfolio(item: PortfolioEntity)

    @Query("DELETE FROM portfolios WHERE id = :id")
    suspend fun deletePortfolio(id: String)

    @Query("SELECT * FROM portfolio_transactions ORDER BY dateEpochMillis DESC")
    fun observeAllTransactions(): Flow<List<PortfolioTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(item: PortfolioTransactionEntity)

    @Query("DELETE FROM portfolio_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    // Paper Trading
    @Query("SELECT * FROM paper_orders ORDER BY createdAtUtc DESC")
    fun observePaperOrders(): Flow<List<PaperOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaperOrder(item: PaperOrderEntity)

    @Query("DELETE FROM paper_orders")
    suspend fun clearPaperOrders()

    // Alerts
    @Query("SELECT * FROM price_alerts ORDER BY createdAtUtc DESC")
    fun observeAlerts(): Flow<List<PriceAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlert(item: PriceAlertEntity)

    @Query("DELETE FROM price_alerts WHERE id = :id")
    suspend fun deleteAlert(id: String)

    @Query("SELECT * FROM alert_events ORDER BY triggeredAtUtc DESC LIMIT 50")
    fun observeAlertEvents(): Flow<List<AlertEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlertEvent(item: AlertEventEntity)

    // Notes
    @Query("SELECT * FROM research_notes WHERE symbol = :symbol LIMIT 1")
    fun observeNote(symbol: String): Flow<ResearchNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: ResearchNoteEntity)

    // Search history
    @Query("SELECT * FROM recent_searches ORDER BY searchedAtUtc DESC LIMIT 12")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentSearch(item: RecentSearchEntity)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    // Bookmarks
    @Query("SELECT * FROM bookmarked_news")
    fun observeBookmarkedNews(): Flow<List<BookmarkedNewsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(item: BookmarkedNewsEntity)

    @Query("DELETE FROM bookmarked_news WHERE articleId = :articleId")
    suspend fun deleteBookmark(articleId: String)

    // Chart Drawings
    @Query("SELECT * FROM chart_drawings WHERE symbol = :symbol")
    fun observeChartDrawings(symbol: String): Flow<List<ChartDrawingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChartDrawing(item: ChartDrawingEntity)

    @Query("DELETE FROM chart_drawings WHERE id = :id")
    suspend fun deleteChartDrawing(id: String)

    // Recently viewed
    @Query("SELECT * FROM recently_viewed ORDER BY viewedAtUtc DESC LIMIT 15")
    fun observeRecentlyViewed(): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyViewed(item: RecentlyViewedEntity)
}

@Database(
    entities = [
        CachedStockEntity::class,
        SavedScreenerEntity::class,
        WatchlistEntity::class,
        WatchlistItemEntity::class,
        PortfolioEntity::class,
        PortfolioTransactionEntity::class,
        PaperOrderEntity::class,
        PriceAlertEntity::class,
        AlertEventEntity::class,
        ResearchNoteEntity::class,
        RecentSearchEntity::class,
        BookmarkedNewsEntity::class,
        ChartDrawingEntity::class,
        RecentlyViewedEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StockLensDatabase : RoomDatabase() {
    abstract fun dao(): StockLensDao
}
