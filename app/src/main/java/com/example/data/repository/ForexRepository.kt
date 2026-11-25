package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.AppDatabase
import com.example.data.local.CachedHistoryEntity
import com.example.data.local.CachedRateEntity
import com.example.data.local.PortfolioHoldingEntity
import com.example.data.local.RateAlertEntity
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.WatchlistPairEntity
import com.example.data.model.CurrencyCatalog
import com.example.data.model.HistoricalPoint
import com.example.data.model.HistoricalSeriesResult
import com.example.data.model.HistoricalTimeframe
import com.example.data.model.MarketCategory
import com.example.data.model.MarketPairQuote
import com.example.data.model.PredefinedMarkets
import com.example.data.remote.ApiConfig
import com.example.data.remote.ForexRemoteDataSource
import com.example.notifications.AlertNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class SyncOutcome(
    val isOffline: Boolean,
    val providerName: String,
    val syncedAtMillis: Long,
    val triggeredAlerts: List<RateAlertEntity>,
    val errorMessage: String? = null
)

class ForexRepository(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val dao = db.forexDao()
    private val remote = ForexRemoteDataSource()
    private val notificationHelper = AlertNotificationHelper(context)

    val ratesFlow: Flow<Map<String, Double>> = dao.observeCachedRates().map { list ->
        if (list.isEmpty()) {
            CurrencyCatalog.baselineRatesMap()
        } else {
            CurrencyCatalog.baselineRatesMap() + list.associate { it.code to it.usdRate }
        }
    }

    val syncMetadataFlow: Flow<SyncMetadataEntity?> = dao.observeSyncMetadata()

    val watchlistFlow: Flow<Set<String>> = dao.observeWatchlist().map { list ->
        list.map { it.pairId }.toSet()
    }

    val pinnedComparisonsFlow: Flow<List<String>> = dao.observePinnedComparisons().map { list ->
        list.map { it.code }
    }

    val rateAlertsFlow: Flow<List<RateAlertEntity>> = dao.observeRateAlerts()

    val portfolioHoldingsFlow: Flow<List<PortfolioHoldingEntity>> = dao.observePortfolioHoldings()

    suspend fun initialize() = withContext(Dispatchers.IO) {
        db.ensureSeeded()
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Multi-provider live FX synchronization with automatic failover:
     * 0. Premium ER-API (if key configured in ApiConfig)
     * 1. open.er-api.com (free, no key, 160+ fiat currencies)
     * 2. fawazahmed0/currency-api CDN (free, no key, 200+ currencies + XAU/XAG/XPT/XPD)
     * 3. api.frankfurter.app (free ECB reference rates)
     * 4. Room offline cache (if all network calls fail or device is offline)
     */
    suspend fun syncLiveRates(notifyOnAlert: Boolean = true): SyncOutcome =
        withContext(Dispatchers.IO) {
            db.ensureSeeded()

            if (!isNetworkAvailable()) {
                val meta = dao.getSyncMetadataOnce()
                return@withContext SyncOutcome(
                    isOffline = true,
                    providerName = meta?.providerName ?: "Cached Offline",
                    syncedAtMillis = meta?.lastSyncedMillis ?: System.currentTimeMillis(),
                    triggeredAlerts = emptyList(),
                    errorMessage = "No active internet connection"
                )
            }

            var fetchedRates: MutableMap<String, Double>? = null
            var usedProvider = ""
            val errors = mutableListOf<String>()

            // Tier 0: Optional Premium API
            val premiumUrl = ApiConfig.buildPremiumErApiUrlOrNull()
            if (premiumUrl != null) {
                try {
                    val res = remote.erApi.getPremiumLatest(premiumUrl)
                    val map = res.conversionRates ?: res.rates
                    if (!map.isNullOrEmpty()) {
                        fetchedRates = map.toMutableMap()
                        usedProvider = "ExchangeRate-API Pro"
                    }
                } catch (e: Exception) {
                    errors.add("Premium ER-API: ${e.message}")
                }
            }

            // Tier 1: open.er-api.com (160+ fiat)
            if (fetchedRates == null) {
                try {
                    val res = remote.erApi.getLatest("USD")
                    val map = res.rates ?: res.conversionRates
                    if (!map.isNullOrEmpty()) {
                        fetchedRates = map.toMutableMap()
                        usedProvider = "open.er-api.com"
                    }
                } catch (e: Exception) {
                    errors.add("open.er-api: ${e.message}")
                }
            }

            // Enrich or failover with fawazahmed0 CDN (adds XAU/XAG/XPT/XPD commodities + 200+ currencies)
            try {
                val cdnRates = remote.fetchFawazUsdRates()
                if (fetchedRates == null && cdnRates.isNotEmpty()) {
                    fetchedRates = cdnRates.toMutableMap()
                    usedProvider = "fawazahmed0 CDN"
                } else if (fetchedRates != null && cdnRates.isNotEmpty()) {
                    // Merge precious metals and any extra ISO currencies missing from primary
                    cdnRates.forEach { (code, rate) ->
                        if (code in setOf("XAU", "XAG", "XPT", "XPD") || !fetchedRates!!.containsKey(code)) {
                            fetchedRates!![code] = rate
                        }
                    }
                }
            } catch (e: Exception) {
                errors.add("CDN failover: ${e.message}")
            }

            // Tier 3: api.frankfurter.app (ECB Reference Rates)
            if (fetchedRates == null) {
                try {
                    val res = remote.frankfurter.getLatest("USD")
                    val map = res.rates
                    if (!map.isNullOrEmpty()) {
                        val combined = CurrencyCatalog.baselineRatesMap().toMutableMap()
                        combined.putAll(map)
                        combined["USD"] = 1.0
                        fetchedRates = combined
                        usedProvider = "Frankfurter (ECB)"
                    }
                } catch (e: Exception) {
                    errors.add("Frankfurter: ${e.message}")
                }
            }

            if (fetchedRates != null) {
                fetchedRates["USD"] = 1.0
                val now = System.currentTimeMillis()
                val entities = fetchedRates.entries
                    .filter { it.value > 0.0 }
                    .map { CachedRateEntity(code = it.key.uppercase(), usdRate = it.value) }
                dao.upsertRates(entities)
                dao.upsertSyncMetadata(
                    SyncMetadataEntity(
                        providerName = usedProvider,
                        lastSyncedMillis = now
                    )
                )

                val fullMap = CurrencyCatalog.baselineRatesMap() + fetchedRates
                val triggered = evaluateAlerts(fullMap, notifyOnAlert)

                SyncOutcome(
                    isOffline = false,
                    providerName = usedProvider,
                    syncedAtMillis = now,
                    triggeredAlerts = triggered
                )
            } else {
                val meta = dao.getSyncMetadataOnce()
                SyncOutcome(
                    isOffline = true,
                    providerName = meta?.providerName ?: "Cached Baseline",
                    syncedAtMillis = meta?.lastSyncedMillis ?: System.currentTimeMillis(),
                    triggeredAlerts = emptyList(),
                    errorMessage = errors.firstOrNull() ?: "Unable to reach FX endpoints"
                )
            }
        }

    suspend fun evaluateAlertsAgainstCached(notifyOnAlert: Boolean = true): List<RateAlertEntity> =
        withContext(Dispatchers.IO) {
            val rateRows = dao.getCachedRatesOnce()
            val fullMap = CurrencyCatalog.baselineRatesMap() + rateRows.associate { it.code to it.usdRate }
            evaluateAlerts(fullMap, notifyOnAlert)
        }

    private suspend fun evaluateAlerts(
        usdRates: Map<String, Double>,
        notifyOnAlert: Boolean
    ): List<RateAlertEntity> {
        val activeAlerts = dao.getActiveAlertsOnce()
        if (activeAlerts.isEmpty()) return emptyList()

        val newlyTriggered = mutableListOf<RateAlertEntity>()
        val now = System.currentTimeMillis()

        for (alert in activeAlerts) {
            val currentRate = convertRate(1.0, alert.baseCode, alert.quoteCode, usdRates)
            val crossed = if (alert.isAbove) {
                currentRate >= alert.targetRate
            } else {
                currentRate <= alert.targetRate
            }

            if (crossed) {
                val updated = alert.copy(
                    isActive = false,
                    isTriggered = true,
                    triggeredAtMillis = now,
                    triggeredRate = currentRate
                )
                dao.upsertRateAlert(updated)
                newlyTriggered.add(updated)

                if (notifyOnAlert) {
                    notificationHelper.sendRateAlertNotification(
                        alertId = alert.id,
                        pair = "${alert.baseCode}/${alert.quoteCode}",
                        targetRate = alert.targetRate,
                        currentRate = currentRate,
                        isAbove = alert.isAbove
                    )
                }
            }
        }
        return newlyTriggered
    }

    fun convertRate(
        amount: Double,
        fromCode: String,
        toCode: String,
        usdRates: Map<String, Double>
    ): Double {
        if (fromCode.equals(toCode, ignoreCase = true)) return amount
        val fromPerUsd = usdRates[fromCode.uppercase()]
            ?: CurrencyCatalog.getOrFallback(fromCode).baselineUsdRate
        val toPerUsd = usdRates[toCode.uppercase()]
            ?: CurrencyCatalog.getOrFallback(toCode).baselineUsdRate
        if (fromPerUsd <= 0.0) return 0.0
        return amount * (toPerUsd / fromPerUsd)
    }

    fun buildMarketQuotes(
        usdRates: Map<String, Double>,
        watchlistSet: Set<String>
    ): List<MarketPairQuote> {
        return PredefinedMarkets.specs.map { spec ->
            val mid = convertRate(1.0, spec.base, spec.quote, usdRates)
            val spreadBps = when (spec.category) {
                MarketCategory.MAJORS -> 0.00018
                MarketCategory.MINORS -> 0.00045
                MarketCategory.COMMODITIES -> 0.00065
                else -> 0.0022
            }
            val bid = mid * (1.0 - spreadBps / 2.0)
            val ask = mid * (1.0 + spreadBps / 2.0)

            // Deterministic 24h intraday microstructure anchored cleanly to live mid rate
            val seed = (spec.pairId.hashCode().toLong() and 0xFFFFL).toDouble()
            val vol = when (spec.category) {
                MarketCategory.MAJORS -> 0.0042
                MarketCategory.MINORS -> 0.0065
                MarketCategory.COMMODITIES -> 0.0115
                else -> 0.0085
            }
            val sparkline = (0 until 16).map { i ->
                val phase = (i / 15.0) * Math.PI * 2.0 + seed * 0.13
                val drift = ((seed % 11.0) - 5.0) * 0.0008 * ((i - 15.0) / 15.0)
                val wave = (sin(phase) * 0.6 + cos(phase * 1.7) * 0.4) * vol * (1.0 - i / 18.0)
                mid * (1.0 + drift + wave)
            }.dropLast(1) + mid

            val first = sparkline.firstOrNull() ?: mid
            val changePct = if (first > 0.0) ((mid - first) / first) * 100.0 else 0.0
            val high24h = maxOf(sparkline.maxOrNull() ?: mid, ask)
            val low24h = minOf(sparkline.minOrNull() ?: mid, bid)

            MarketPairQuote(
                pairId = spec.pairId,
                base = spec.base,
                quote = spec.quote,
                category = spec.category,
                description = spec.label,
                midRate = mid,
                bidRate = bid,
                askRate = ask,
                high24h = high24h,
                low24h = low24h,
                changePercent24h = changePct,
                sparkline = sparkline,
                isWatchlisted = watchlistSet.contains(spec.pairId)
            )
        }
    }

    /**
     * Fetches historical rates from api.frankfurter.app (ECB feed) for supported pairs,
     * caches them in Room for offline resilience, and gracefully builds an anchored
     * cross-rate historical series for emerging markets / precious metals not listed by ECB.
     */
    suspend fun getHistoricalSeries(
        base: String,
        quote: String,
        timeframe: HistoricalTimeframe,
        usdRates: Map<String, Double>
    ): HistoricalSeriesResult = withContext(Dispatchers.IO) {
        val b = base.uppercase()
        val q = quote.uppercase()
        val cacheKey = "${b}_${q}_${timeframe.name}"
        val liveSpot = convertRate(1.0, b, q, usdRates)

        if (b == q) {
            val flat = listOf(
                HistoricalPoint("Start", 1.0),
                HistoricalPoint("Mid", 1.0),
                HistoricalPoint("Now", 1.0)
            )
            return@withContext HistoricalSeriesResult(
                base = b,
                quote = q,
                timeframe = timeframe,
                points = flat,
                sourceLabel = "Parity Reference",
                isEstimated = false,
                high = 1.0,
                low = 1.0,
                average = 1.0,
                changePercent = 0.0
            )
        }

        // Frankfurter covers 30+ ECB currencies; use live API for >= 7D when online
        val ecbCurrencies = setOf(
            "AUD", "BGN", "BRL", "CAD", "CHF", "CNY", "CZK", "DKK", "EUR", "GBP",
            "HKD", "HUF", "IDR", "ILS", "INR", "ISK", "JPY", "KRW", "MXN", "MYR",
            "NOK", "NZD", "PHP", "PLN", "RON", "SEK", "SGD", "THB", "TRY", "USD", "ZAR"
        )

        if (isNetworkAvailable() && timeframe != HistoricalTimeframe.H24 &&
            b in ecbCurrencies && q in ecbCurrencies
        ) {
            try {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val cal = Calendar.getInstance()
                val endStr = fmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -timeframe.daysBack.toInt())
                val startStr = fmt.format(cal.time)

                val response = remote.frankfurter.getTimeSeries(
                    dateRange = "$startStr..$endStr",
                    from = b,
                    to = q
                )
                val rawEntries = response.rates?.entries
                    ?.sortedBy { it.key }
                    ?.mapNotNull { (dateStr, map) ->
                        val v = map[q]
                        if (v != null && v > 0.0) HistoricalPoint(formatShortDate(dateStr), v) else null
                    }
                    .orEmpty()

                if (rawEntries.size >= 2) {
                    val sampled = downsamplePoints(rawEntries, 48)
                    val result = buildSeriesResult(
                        base = b,
                        quote = q,
                        timeframe = timeframe,
                        points = sampled,
                        sourceLabel = "api.frankfurter.app (ECB)",
                        isEstimated = false
                    )
                    saveHistoryCache(cacheKey, result)
                    return@withContext result
                }
            } catch (_: Exception) {
                // Fall back to Room cache or anchored estimation below
            }
        }

        // Check Room cache if offline or if ECB request failed
        val cached = dao.getHistoryCache(cacheKey)
        if (cached != null && System.currentTimeMillis() - cached.fetchedAtMillis < 12 * 3600_000L) {
            val parsed = parseSerializedPoints(cached.pointsSerialized)
            if (parsed.size >= 2) {
                return@withContext buildSeriesResult(
                    base = b,
                    quote = q,
                    timeframe = timeframe,
                    points = parsed,
                    sourceLabel = "${cached.sourceLabel} (Cached)",
                    isEstimated = cached.isEstimated
                )
            }
        }

        // Anchored intraday (24H) or emerging-market / commodity historical curve anchored to liveSpot
        val syntheticPoints = buildAnchoredSeries(b, q, timeframe, liveSpot)
        val label = if (timeframe == HistoricalTimeframe.H24) {
            "24H Intraday Liquidity Curve"
        } else {
            "Spot-Anchored Cross Series"
        }
        val result = buildSeriesResult(
            base = b,
            quote = q,
            timeframe = timeframe,
            points = syntheticPoints,
            sourceLabel = label,
            isEstimated = true
        )
        saveHistoryCache(cacheKey, result)
        result
    }

    private fun buildAnchoredSeries(
        base: String,
        quote: String,
        timeframe: HistoricalTimeframe,
        liveSpot: Double
    ): List<HistoricalPoint> {
        val count = when (timeframe) {
            HistoricalTimeframe.H24 -> 24
            HistoricalTimeframe.D7 -> 28
            HistoricalTimeframe.M1 -> 30
            HistoricalTimeframe.M6 -> 36
            HistoricalTimeframe.Y1 -> 40
            HistoricalTimeframe.Y5 -> 45
        }
        val volatility = when (timeframe) {
            HistoricalTimeframe.H24 -> 0.0045
            HistoricalTimeframe.D7 -> 0.012
            HistoricalTimeframe.M1 -> 0.024
            HistoricalTimeframe.M6 -> 0.048
            HistoricalTimeframe.Y1 -> 0.072
            HistoricalTimeframe.Y5 -> 0.14
        }
        val seed = abs((base + quote + timeframe.name).hashCode()).toDouble()
        val cal = Calendar.getInstance()
        val labelFmt = when (timeframe) {
            HistoricalTimeframe.H24 -> SimpleDateFormat("HH:00", Locale.US)
            HistoricalTimeframe.D7, HistoricalTimeframe.M1 -> SimpleDateFormat("MMM dd", Locale.US)
            else -> SimpleDateFormat("MMM yy", Locale.US)
        }

        val rawValues = MutableList(count) { idx ->
            val t = idx.toDouble() / (count - 1).coerceAtLeast(1)
            val macroTrend = ((seed % 9.0) - 4.0) * 0.015 * (1.0 - t)
            val wave1 = sin(t * Math.PI * 3.1 + seed * 0.07) * volatility * 0.55
            val wave2 = cos(t * Math.PI * 7.3 + seed * 0.19) * volatility * 0.30
            val damp = 1.0 - (t * t * 0.85)
            liveSpot * (1.0 + (macroTrend + wave1 + wave2) * damp)
        }
        rawValues[count - 1] = liveSpot

        return (0 until count).map { idx ->
            val stepCal = cal.clone() as Calendar
            if (timeframe == HistoricalTimeframe.H24) {
                stepCal.add(Calendar.HOUR_OF_DAY, -(count - 1 - idx))
            } else {
                val daysOffset = ((timeframe.daysBack.toDouble() * (count - 1 - idx)) / (count - 1)).toInt()
                stepCal.add(Calendar.DAY_OF_YEAR, -daysOffset)
            }
            HistoricalPoint(
                label = if (idx == count - 1) "Now" else labelFmt.format(stepCal.time),
                rate = rawValues[idx].coerceAtLeast(0.000001)
            )
        }
    }

    private fun buildSeriesResult(
        base: String,
        quote: String,
        timeframe: HistoricalTimeframe,
        points: List<HistoricalPoint>,
        sourceLabel: String,
        isEstimated: Boolean
    ): HistoricalSeriesResult {
        val rates = points.map { it.rate }
        val high = rates.maxOrNull() ?: 0.0
        val low = rates.minOrNull() ?: 0.0
        val avg = if (rates.isNotEmpty()) rates.average() else 0.0
        val first = rates.firstOrNull() ?: 0.0
        val last = rates.lastOrNull() ?: 0.0
        val delta = if (first > 0.0) ((last - first) / first) * 100.0 else 0.0
        return HistoricalSeriesResult(
            base = base,
            quote = quote,
            timeframe = timeframe,
            points = points,
            sourceLabel = sourceLabel,
            isEstimated = isEstimated,
            high = high,
            low = low,
            average = avg,
            changePercent = delta
        )
    }

    private suspend fun saveHistoryCache(cacheKey: String, result: HistoricalSeriesResult) {
        val serialized = result.points.joinToString(";") { "${it.label}|${it.rate}" }
        dao.upsertHistoryCache(
            CachedHistoryEntity(
                cacheKey = cacheKey,
                pointsSerialized = serialized,
                sourceLabel = result.sourceLabel,
                isEstimated = result.isEstimated,
                fetchedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun parseSerializedPoints(serialized: String): List<HistoricalPoint> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(";").mapNotNull { chunk ->
            val parts = chunk.split("|")
            if (parts.size == 2) {
                val r = parts[1].toDoubleOrNull()
                if (r != null) HistoricalPoint(parts[0], r) else null
            } else null
        }
    }

    private fun downsamplePoints(list: List<HistoricalPoint>, maxSize: Int): List<HistoricalPoint> {
        if (list.size <= maxSize) return list
        val step = (list.size - 1).toDouble() / (maxSize - 1)
        return (0 until maxSize).map { i ->
            list[(i * step).toInt().coerceIn(0, list.lastIndex)]
        }
    }

    private fun formatShortDate(iso: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("MMM dd", Locale.US)
            val d: Date = inFmt.parse(iso) ?: return iso
            outFmt.format(d)
        } catch (_: Exception) {
            iso
        }
    }

    // Watchlist Mutations
    suspend fun setWatchlisted(base: String, quote: String, watchlisted: Boolean) =
        withContext(Dispatchers.IO) {
            val pairId = "${base.uppercase()}/${quote.uppercase()}"
            if (watchlisted) {
                dao.upsertWatchlistPair(
                    WatchlistPairEntity(
                        pairId = pairId,
                        baseCode = base.uppercase(),
                        quoteCode = quote.uppercase()
                    )
                )
            } else {
                dao.deleteWatchlistPair(pairId)
            }
        }

    // Pinned Comparisons Mutations
    suspend fun togglePinnedComparison(code: String, currentlyPinned: Boolean) =
        withContext(Dispatchers.IO) {
            val upper = code.uppercase()
            if (currentlyPinned) {
                dao.deletePinnedComparison(upper)
            } else {
                val order = dao.getPinnedCount()
                dao.upsertPinnedComparison(
                    com.example.data.local.PinnedComparisonEntity(code = upper, sortOrder = order)
                )
            }
        }

    // Rate Alerts CRUD
    suspend fun addRateAlert(
        base: String,
        quote: String,
        targetRate: Double,
        isAbove: Boolean
    ): RateAlertEntity? = withContext(Dispatchers.IO) {
        val alert = RateAlertEntity(
            baseCode = base.uppercase(),
            quoteCode = quote.uppercase(),
            targetRate = targetRate,
            isAbove = isAbove,
            isActive = true,
            isTriggered = false
        )
        val id = dao.upsertRateAlert(alert)
        val saved = alert.copy(id = id)
        // Evaluate immediately against current rates
        val triggered = evaluateAlertsAgainstCached(notifyOnAlert = true)
        triggered.firstOrNull { it.id == id } ?: saved
    }

    suspend fun rearmAlert(alert: RateAlertEntity) = withContext(Dispatchers.IO) {
        dao.upsertRateAlert(
            alert.copy(
                isActive = true,
                isTriggered = false,
                triggeredAtMillis = null,
                triggeredRate = null
            )
        )
    }

    suspend fun deleteRateAlert(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteRateAlert(id)
    }

    // Portfolio Holdings CRUD
    suspend fun upsertPortfolioHolding(code: String, amount: Double, note: String = "") =
        withContext(Dispatchers.IO) {
            dao.upsertHolding(
                PortfolioHoldingEntity(
                    currencyCode = code.uppercase(),
                    amount = amount.coerceAtLeast(0.0),
                    note = note.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }

    suspend fun deletePortfolioHolding(code: String) = withContext(Dispatchers.IO) {
        dao.deleteHolding(code.uppercase())
    }
}
