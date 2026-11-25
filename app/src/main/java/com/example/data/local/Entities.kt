package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_rates")
data class CachedRateEntity(
    @PrimaryKey val code: String,
    val usdRate: Double
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val providerName: String,
    val lastSyncedMillis: Long
)

@Entity(tableName = "watchlist_pairs")
data class WatchlistPairEntity(
    @PrimaryKey val pairId: String,
    val baseCode: String,
    val quoteCode: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "pinned_comparisons")
data class PinnedComparisonEntity(
    @PrimaryKey val code: String,
    val sortOrder: Int
)

@Entity(tableName = "rate_alerts")
data class RateAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val baseCode: String,
    val quoteCode: String,
    val targetRate: Double,
    val isAbove: Boolean,
    val isActive: Boolean = true,
    val isTriggered: Boolean = false,
    val triggeredAtMillis: Long? = null,
    val triggeredRate: Double? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_holdings")
data class PortfolioHoldingEntity(
    @PrimaryKey val currencyCode: String,
    val amount: Double,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_history")
data class CachedHistoryEntity(
    @PrimaryKey val cacheKey: String,
    val pointsSerialized: String,
    val sourceLabel: String,
    val isEstimated: Boolean,
    val fetchedAtMillis: Long
)
