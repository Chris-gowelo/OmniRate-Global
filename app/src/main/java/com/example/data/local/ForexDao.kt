package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ForexDao {
    // Cached FX Rates
    @Query("SELECT * FROM cached_rates")
    fun observeCachedRates(): Flow<List<CachedRateEntity>>

    @Query("SELECT * FROM cached_rates")
    suspend fun getCachedRatesOnce(): List<CachedRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRates(rates: List<CachedRateEntity>)

    // Sync Metadata
    @Query("SELECT * FROM sync_metadata WHERE id = 1")
    fun observeSyncMetadata(): Flow<SyncMetadataEntity?>

    @Query("SELECT * FROM sync_metadata WHERE id = 1")
    suspend fun getSyncMetadataOnce(): SyncMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(metadata: SyncMetadataEntity)

    // Watchlist Pairs
    @Query("SELECT * FROM watchlist_pairs ORDER BY addedAtMillis ASC")
    fun observeWatchlist(): Flow<List<WatchlistPairEntity>>

    @Query("SELECT COUNT(*) FROM watchlist_pairs")
    suspend fun getWatchlistCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlistPair(pair: WatchlistPairEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWatchlistPairs(pairs: List<WatchlistPairEntity>)

    @Query("DELETE FROM watchlist_pairs WHERE pairId = :pairId")
    suspend fun deleteWatchlistPair(pairId: String)

    // Pinned Comparisons
    @Query("SELECT * FROM pinned_comparisons ORDER BY sortOrder ASC")
    fun observePinnedComparisons(): Flow<List<PinnedComparisonEntity>>

    @Query("SELECT COUNT(*) FROM pinned_comparisons")
    suspend fun getPinnedCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPinnedComparisons(items: List<PinnedComparisonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPinnedComparison(item: PinnedComparisonEntity)

    @Query("DELETE FROM pinned_comparisons WHERE code = :code")
    suspend fun deletePinnedComparison(code: String)

    // Rate Alerts
    @Query("SELECT * FROM rate_alerts ORDER BY createdAtMillis DESC")
    fun observeRateAlerts(): Flow<List<RateAlertEntity>>

    @Query("SELECT * FROM rate_alerts WHERE isActive = 1")
    suspend fun getActiveAlertsOnce(): List<RateAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRateAlert(alert: RateAlertEntity): Long

    @Query("DELETE FROM rate_alerts WHERE id = :id")
    suspend fun deleteRateAlert(id: Long)

    // Portfolio Holdings
    @Query("SELECT * FROM portfolio_holdings ORDER BY updatedAtMillis DESC")
    fun observePortfolioHoldings(): Flow<List<PortfolioHoldingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHolding(holding: PortfolioHoldingEntity)

    @Query("DELETE FROM portfolio_holdings WHERE currencyCode = :code")
    suspend fun deleteHolding(code: String)

    // Historical Chart Cache
    @Query("SELECT * FROM cached_history WHERE cacheKey = :cacheKey")
    suspend fun getHistoryCache(cacheKey: String): CachedHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistoryCache(entity: CachedHistoryEntity)
}
