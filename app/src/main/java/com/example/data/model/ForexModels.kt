package com.example.data.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class MarketCategory(val label: String) {
    WATCHLIST("Watchlist"),
    MAJORS("Majors"),
    MINORS("Minors"),
    EXOTICS("Exotics & EM"),
    COMMODITIES("Commodities")
}

data class MarketPairSpec(
    val base: String,
    val quote: String,
    val category: MarketCategory,
    val label: String
) {
    val pairId: String get() = "$base/$quote"
}

data class MarketPairQuote(
    val pairId: String,
    val base: String,
    val quote: String,
    val category: MarketCategory,
    val description: String,
    val midRate: Double,
    val bidRate: Double,
    val askRate: Double,
    val high24h: Double,
    val low24h: Double,
    val changePercent24h: Double,
    val sparkline: List<Double>,
    val isWatchlisted: Boolean
)

enum class HistoricalTimeframe(val label: String, val daysBack: Long) {
    H24("24H", 1),
    D7("7D", 7),
    M1("1M", 30),
    M6("6M", 180),
    Y1("1Y", 365),
    Y5("5Y", 1825)
}

data class HistoricalPoint(
    val label: String,
    val rate: Double
)

data class HistoricalSeriesResult(
    val base: String,
    val quote: String,
    val timeframe: HistoricalTimeframe,
    val points: List<HistoricalPoint>,
    val sourceLabel: String,
    val isEstimated: Boolean,
    val high: Double,
    val low: Double,
    val average: Double,
    val changePercent: Double
)

data class TradingSessionInfo(
    val city: String,
    val marketName: String,
    val openHourUtc: Int,
    val closeHourUtc: Int,
    val localWindowText: String,
    val isOpen: Boolean,
    val progressFraction: Float,
    val statusNote: String
)

data class RateSyncStatus(
    val isOfflineMode: Boolean = false,
    val isSyncing: Boolean = false,
    val providerName: String = "Cached Baseline",
    val lastSyncedMillis: Long = System.currentTimeMillis(),
    val lastSyncedFormatted: String = "Baseline Snapshot",
    val activeCurrencyCount: Int = CurrencyCatalog.all.size,
    val errorNote: String? = null
)

enum class SpreadPreset(val label: String, val percent: Double, val subtitle: String) {
    MID_MARKET("Mid-Market", 0.0, "0.0% Interbank Spot"),
    FINTECH("Fintech / Transfer", 0.65, "0.65% Low-Cost Corridor"),
    COMMERCIAL_BANK("Commercial Bank", 2.5, "2.5% Retail Wire"),
    BUREAU_DE_CHANGE("Bureau / Airport", 4.5, "4.5% Cash Desk")
}

object PredefinedMarkets {
    val specs: List<MarketPairSpec> = listOf(
        // Majors
        MarketPairSpec("EUR", "USD", MarketCategory.MAJORS, "Euro / US Dollar"),
        MarketPairSpec("USD", "JPY", MarketCategory.MAJORS, "US Dollar / Japanese Yen"),
        MarketPairSpec("GBP", "USD", MarketCategory.MAJORS, "British Pound / US Dollar"),
        MarketPairSpec("USD", "CHF", MarketCategory.MAJORS, "US Dollar / Swiss Franc"),
        MarketPairSpec("AUD", "USD", MarketCategory.MAJORS, "Australian Dollar / US Dollar"),
        MarketPairSpec("USD", "CAD", MarketCategory.MAJORS, "US Dollar / Canadian Dollar"),
        MarketPairSpec("NZD", "USD", MarketCategory.MAJORS, "New Zealand Dollar / US Dollar"),

        // Minors
        MarketPairSpec("EUR", "GBP", MarketCategory.MINORS, "Euro / British Pound"),
        MarketPairSpec("EUR", "JPY", MarketCategory.MINORS, "Euro / Japanese Yen"),
        MarketPairSpec("GBP", "JPY", MarketCategory.MINORS, "British Pound / Japanese Yen"),
        MarketPairSpec("EUR", "CHF", MarketCategory.MINORS, "Euro / Swiss Franc"),
        MarketPairSpec("AUD", "JPY", MarketCategory.MINORS, "Australian Dollar / Yen"),
        MarketPairSpec("GBP", "CAD", MarketCategory.MINORS, "British Pound / Canadian Dollar"),
        MarketPairSpec("EUR", "AUD", MarketCategory.MINORS, "Euro / Australian Dollar"),
        MarketPairSpec("CHF", "JPY", MarketCategory.MINORS, "Swiss Franc / Japanese Yen"),

        // Exotics & Emerging Markets (Highlighting Africa, Asia, MENA, LatAm)
        MarketPairSpec("USD", "MWK", MarketCategory.EXOTICS, "US Dollar / Malawian Kwacha"),
        MarketPairSpec("USD", "ZAR", MarketCategory.EXOTICS, "US Dollar / South African Rand"),
        MarketPairSpec("USD", "KES", MarketCategory.EXOTICS, "US Dollar / Kenyan Shilling"),
        MarketPairSpec("USD", "NGN", MarketCategory.EXOTICS, "US Dollar / Nigerian Naira"),
        MarketPairSpec("USD", "GHS", MarketCategory.EXOTICS, "US Dollar / Ghanaian Cedi"),
        MarketPairSpec("USD", "TZS", MarketCategory.EXOTICS, "US Dollar / Tanzanian Shilling"),
        MarketPairSpec("USD", "ZMW", MarketCategory.EXOTICS, "US Dollar / Zambian Kwacha"),
        MarketPairSpec("USD", "AED", MarketCategory.EXOTICS, "US Dollar / UAE Dirham"),
        MarketPairSpec("USD", "CNY", MarketCategory.EXOTICS, "US Dollar / Chinese Yuan"),
        MarketPairSpec("USD", "INR", MarketCategory.EXOTICS, "US Dollar / Indian Rupee"),
        MarketPairSpec("USD", "BRL", MarketCategory.EXOTICS, "US Dollar / Brazilian Real"),
        MarketPairSpec("USD", "MXN", MarketCategory.EXOTICS, "US Dollar / Mexican Peso"),
        MarketPairSpec("USD", "EGP", MarketCategory.EXOTICS, "US Dollar / Egyptian Pound"),
        MarketPairSpec("USD", "TRY", MarketCategory.EXOTICS, "US Dollar / Turkish Lira"),
        MarketPairSpec("EUR", "ZAR", MarketCategory.EXOTICS, "Euro / South African Rand"),
        MarketPairSpec("GBP", "MWK", MarketCategory.EXOTICS, "Pound / Malawian Kwacha"),

        // Commodities (Precious Metals)
        MarketPairSpec("XAU", "USD", MarketCategory.COMMODITIES, "Gold Spot / US Dollar (oz)"),
        MarketPairSpec("XAG", "USD", MarketCategory.COMMODITIES, "Silver Spot / US Dollar (oz)"),
        MarketPairSpec("XAU", "EUR", MarketCategory.COMMODITIES, "Gold Spot / Euro (oz)"),
        MarketPairSpec("XAU", "GBP", MarketCategory.COMMODITIES, "Gold Spot / British Pound (oz)"),
        MarketPairSpec("XAU", "ZAR", MarketCategory.COMMODITIES, "Gold Spot / South African Rand"),
        MarketPairSpec("XPT", "USD", MarketCategory.COMMODITIES, "Platinum Spot / US Dollar (oz)")
    )

    val defaultWatchlistPairs = setOf(
        "USD/MWK", "EUR/USD", "GBP/USD", "USD/ZAR", "USD/KES", "USD/NGN", "XAU/USD"
    )
}

object RateFormatters {
    private val symbols = DecimalFormatSymbols(Locale.US)

    fun formatRate(rate: Double): String {
        val absVal = abs(rate)
        val pattern = when {
            absVal == 0.0 -> "0.0000"
            absVal >= 1000.0 -> "#,##0.00"
            absVal >= 100.0 -> "#,##0.000"
            absVal >= 1.0 -> "#,##0.0000"
            absVal >= 0.01 -> "0.00000"
            else -> "0.000000"
        }
        return DecimalFormat(pattern, symbols).format(rate)
    }

    fun formatAmount(amount: Double): String {
        val absVal = abs(amount)
        val pattern = when {
            absVal == 0.0 -> "0.00"
            absVal >= 10000.0 -> "#,##0.00"
            absVal >= 1.0 -> "#,##0.00"
            absVal >= 0.001 -> "0.0000"
            else -> "0.000000"
        }
        return DecimalFormat(pattern, symbols).format(amount)
    }

    fun formatPercent(pct: Double): String {
        val sign = if (pct >= 0.0) "+" else ""
        return "$sign${DecimalFormat("0.00", symbols).format(pct)}%"
    }
}
