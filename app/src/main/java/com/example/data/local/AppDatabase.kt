package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CurrencyCatalog
import com.example.data.model.PredefinedMarkets

@Database(
    entities = [
        CachedRateEntity::class,
        SyncMetadataEntity::class,
        WatchlistPairEntity::class,
        PinnedComparisonEntity::class,
        RateAlertEntity::class,
        PortfolioHoldingEntity::class,
        CachedHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun forexDao(): ForexDao

    suspend fun ensureSeeded() {
        val dao = forexDao()
        if (dao.getCachedRatesOnce().isEmpty()) {
            val baseline = CurrencyCatalog.baselineRatesMap().map { (code, rate) ->
                CachedRateEntity(code = code, usdRate = rate)
            }
            dao.upsertRates(baseline)
            dao.upsertSyncMetadata(
                SyncMetadataEntity(
                    providerName = "Embedded Baseline Snapshot",
                    lastSyncedMillis = System.currentTimeMillis()
                )
            )
        }
        if (dao.getWatchlistCount() == 0) {
            val defaults = PredefinedMarkets.defaultWatchlistPairs.mapIndexed { idx, pairId ->
                val parts = pairId.split("/")
                WatchlistPairEntity(
                    pairId = pairId,
                    baseCode = parts[0],
                    quoteCode = parts[1],
                    addedAtMillis = System.currentTimeMillis() + idx
                )
            }
            dao.insertWatchlistPairs(defaults)
        }
        if (dao.getPinnedCount() == 0) {
            val defaultPins = listOf("EUR", "GBP", "MWK", "ZAR", "KES", "NGN", "CNY", "JPY", "AED")
                .mapIndexed { index, code -> PinnedComparisonEntity(code = code, sortOrder = index) }
            dao.insertPinnedComparisons(defaultPins)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "omnirate_global_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
